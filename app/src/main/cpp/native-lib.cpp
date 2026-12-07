
#include <jni.h>
#include <cstdint>
#include <cstdlib>
#include <array>
#include <vector>
#include <mutex>
#include <algorithm>
#include <atomic>
#include <condition_variable>
#include <chrono>
#include <deque>

#include <sameboy/gb.h>

namespace {

constexpr int SCREEN_WIDTH = 160;
constexpr int SCREEN_HEIGHT = 144;
constexpr int AUDIO_SAMPLE_RATE = 48000;
constexpr int AUDIO_BUFFER_FRAMES = 16384;
constexpr int AUDIO_MIN_READ_FRAMES = 804;

struct Emulator {
    GB_gameboy_t* gb = nullptr;

    std::array<uint32_t, SCREEN_WIDTH * SCREEN_HEIGHT> pixels{};
    std::array<int16_t, AUDIO_BUFFER_FRAMES * 2> audioBuffer{};

    size_t audioReadPosition = 0;
    size_t audioWritePosition = 0;
    size_t audioFrameCount = 0;

    std::mutex coreMutex;
    std::mutex audioMutex;

    std::atomic<int> lastFrameError{0};

    std::atomic<int> serialTransferCount{0};
    std::atomic<int> serialByteCount{0};
    std::atomic<int> serialLastByte{0};

    int serialBitCount = 0;
    uint8_t serialCurrentByte = 0;

    bool romLoaded = false;

    Emulator* linkPeer = nullptr;
    bool linkBitToSend = true;
    bool linkedVblankOccurred = false;

    std::mutex serialMutex;
    std::condition_variable serialCondition;
    std::deque<uint8_t> incomingSerialBytes;

    uint8_t incomingSerialByte = 0xFF;
    int incomingSerialBit = 0;
    bool externalSerialStartSent = false;

    JavaVM* javaVm = nullptr;
    jobject javaOwner = nullptr;
    jmethodID serialByteMethod = nullptr;
    jmethodID serialBitRequestMethod = nullptr;

    std::mutex networkSerialMutex;
    std::condition_variable networkSerialCondition;
    uint64_t networkSerialSequence = 0;
    uint64_t networkWaitingSequence = UINT64_MAX;
    bool networkRemoteBit = true;
    bool networkResponseReady = false;
};

uint32_t encodePixel(
    GB_gameboy_t*,
    uint8_t r,
    uint8_t g,
    uint8_t b
) {
    return 0xFF000000u |
           (static_cast<uint32_t>(r) << 16) |
           (static_cast<uint32_t>(g) << 8) |
           static_cast<uint32_t>(b);
}

void sendSerialByteToJava(Emulator* emulator, uint8_t value) {
    if (!emulator ||
        !emulator->javaVm ||
        !emulator->javaOwner ||
        !emulator->serialByteMethod) {
        return;
    }

    JNIEnv* env = nullptr;
    bool attachedHere = false;

    jint status = emulator->javaVm->GetEnv(
        reinterpret_cast<void**>(&env),
        JNI_VERSION_1_6
    );

    if (status == JNI_EDETACHED) {
        if (emulator->javaVm->AttachCurrentThread(
                &env, nullptr) != JNI_OK) {
            return;
        }

        attachedHere = true;
    } else if (status != JNI_OK || env == nullptr) {
        return;
    }

    env->CallVoidMethod(
        emulator->javaOwner,
        emulator->serialByteMethod,
        static_cast<jint>(value)
    );

    if (env->ExceptionCheck()) {
        env->ExceptionClear();
    }

    if (attachedHere) {
        emulator->javaVm->DetachCurrentThread();
    }
}

void observeSerialBit(
    GB_gameboy_t* gb,
    bool bitToSend
) {
    auto* emulator =
        static_cast<Emulator*>(GB_get_user_data(gb));

    if (!emulator) {
        return;
    }

    if (emulator->serialBitCount == 0) {
        emulator->serialCurrentByte = 0;
        emulator->serialTransferCount.fetch_add(1);

        const uint8_t outgoing =
            GB_read_memory(gb, 0xFF01);

        emulator->serialLastByte.store(
            static_cast<int>(outgoing)
        );

        sendSerialByteToJava(emulator, outgoing);
    }

    if (emulator->serialBitRequestMethod != nullptr &&
        emulator->javaVm != nullptr &&
        emulator->javaOwner != nullptr) {

        const uint64_t sequence =
            emulator->networkSerialSequence++;

        {
            std::lock_guard<std::mutex> lock(
                emulator->networkSerialMutex
            );

            emulator->networkWaitingSequence = sequence;
            emulator->networkResponseReady = false;
        }

        JNIEnv* callbackEnv = nullptr;
        bool attachedHere = false;

        jint status = emulator->javaVm->GetEnv(
            reinterpret_cast<void**>(&callbackEnv),
            JNI_VERSION_1_6
        );

        if (status == JNI_EDETACHED) {
            if (emulator->javaVm->AttachCurrentThread(
                    &callbackEnv, nullptr) == JNI_OK) {
                attachedHere = true;
            }
        }

        if (callbackEnv != nullptr) {
            callbackEnv->CallVoidMethod(
                emulator->javaOwner,
                emulator->serialBitRequestMethod,
                static_cast<jlong>(sequence),
                static_cast<jboolean>(
                    bitToSend ? JNI_TRUE : JNI_FALSE
                )
            );

            if (callbackEnv->ExceptionCheck()) {
                callbackEnv->ExceptionClear();
            }
        }

        if (attachedHere) {
            emulator->javaVm->DetachCurrentThread();
        }
    }

    emulator->serialCurrentByte =
        static_cast<uint8_t>(
            (emulator->serialCurrentByte << 1) |
            (bitToSend ? 1 : 0)
        );

    emulator->serialBitCount++;

    if (emulator->serialBitCount >= 8) {
        emulator->serialByteCount.fetch_add(1);
        emulator->serialBitCount = 0;
        emulator->serialCurrentByte = 0;
    }
}

void linkedSerialBitStart(
    GB_gameboy_t* gb,
    bool bitToSend
) {
    auto* emulator =
        static_cast<Emulator*>(GB_get_user_data(gb));

    if (emulator != nullptr) {
        emulator->linkBitToSend = bitToSend;
    }
}

bool linkedSerialBitEnd(GB_gameboy_t* gb) {
    auto* emulator =
        static_cast<Emulator*>(GB_get_user_data(gb));

    if (emulator == nullptr ||
        emulator->linkPeer == nullptr ||
        emulator->linkPeer->gb == nullptr) {
        return true;
    }

    const bool received =
        GB_serial_get_data_bit(emulator->linkPeer->gb);

    GB_serial_set_data_bit(
        emulator->linkPeer->gb,
        emulator->linkBitToSend
    );

    return received;
}

void linkedVblankCallback(
    GB_gameboy_t* gb,
    GB_vblank_type_t
) {
    auto* emulator =
        static_cast<Emulator*>(GB_get_user_data(gb));

    if (emulator != nullptr) {
        emulator->linkedVblankOccurred = true;
    }
}

bool receiveSerialBit(GB_gameboy_t* gb) {
    auto* emulator =
        static_cast<Emulator*>(GB_get_user_data(gb));

    if (!emulator) {
        return true;
    }

    if (emulator->serialBitRequestMethod != nullptr) {
        std::unique_lock<std::mutex> lock(
            emulator->networkSerialMutex
        );

        const uint64_t expected =
            emulator->networkWaitingSequence;

        if (expected != UINT64_MAX) {
            emulator->networkSerialCondition.wait_for(
                lock,
                std::chrono::milliseconds(1500),
                [&] {
                    return emulator->networkResponseReady ||
                           emulator->networkWaitingSequence != expected;
                }
            );

            if (emulator->networkResponseReady &&
                emulator->networkWaitingSequence == expected) {

                const bool bit = emulator->networkRemoteBit;

                emulator->networkResponseReady = false;
                emulator->networkWaitingSequence = UINT64_MAX;

                return bit;
            }

            emulator->networkWaitingSequence = UINT64_MAX;
            emulator->networkResponseReady = false;
        }
    }

    if (emulator->incomingSerialBit == 0) {
        std::lock_guard<std::mutex> lock(
            emulator->serialMutex
        );

        if (!emulator->incomingSerialBytes.empty()) {
            emulator->incomingSerialByte =
                emulator->incomingSerialBytes.front();

            emulator->incomingSerialBytes.pop_front();
        } else {
            emulator->incomingSerialByte = 0xFF;
        }
    }

    const int shift =
        7 - emulator->incomingSerialBit;

    const bool incomingBit =
        ((emulator->incomingSerialByte >> shift) & 1) != 0;

    emulator->incomingSerialBit =
        (emulator->incomingSerialBit + 1) & 7;

    return incomingBit;
}

void processExternalSerial(Emulator* emulator) {
    if (!emulator || !emulator->gb) {
        return;
    }

    const uint8_t sc =
        GB_read_memory(emulator->gb, 0xFF02);

    const bool active = (sc & 0x80) != 0;
    const bool externalClock = (sc & 0x01) == 0;

    if (!active || !externalClock) {
        emulator->externalSerialStartSent = false;
        return;
    }

    if (!emulator->externalSerialStartSent) {
        const uint8_t outgoing =
            GB_read_memory(emulator->gb, 0xFF01);

        emulator->serialTransferCount.fetch_add(1);
        emulator->serialLastByte.store(
            static_cast<int>(outgoing)
        );

        sendSerialByteToJava(emulator, outgoing);
        emulator->externalSerialStartSent = true;
    }

    uint8_t incoming = 0;
    bool hasIncoming = false;

    {
        std::lock_guard<std::mutex> lock(
            emulator->serialMutex
        );

        if (!emulator->incomingSerialBytes.empty()) {
            incoming =
                emulator->incomingSerialBytes.front();

            emulator->incomingSerialBytes.pop_front();
            hasIncoming = true;
        }
    }

    if (!hasIncoming) {
        return;
    }

    for (int bit = 7; bit >= 0; --bit) {
        const bool value =
            ((incoming >> bit) & 1) != 0;

        GB_serial_set_data_bit(
            emulator->gb,
            value
        );
    }

    emulator->serialByteCount.fetch_add(1);
}

void receiveAudio(
    GB_gameboy_t* gb,
    GB_sample_t* sample
) {
    auto* emulator =
        static_cast<Emulator*>(GB_get_user_data(gb));

    if (emulator == nullptr || sample == nullptr) {
        return;
    }

    std::lock_guard<std::mutex> lock(
        emulator->audioMutex
    );

    if (emulator->audioFrameCount >= AUDIO_BUFFER_FRAMES) {
        emulator->audioReadPosition =
            (emulator->audioReadPosition + 1) %
            AUDIO_BUFFER_FRAMES;

        emulator->audioFrameCount--;
    }

    const size_t position =
        emulator->audioWritePosition * 2;

    emulator->audioBuffer[position] = sample->left;
    emulator->audioBuffer[position + 1] = sample->right;

    emulator->audioWritePosition =
        (emulator->audioWritePosition + 1) %
        AUDIO_BUFFER_FRAMES;

    emulator->audioFrameCount++;
}

Emulator* getEmulator(jlong handle) {
    return reinterpret_cast<Emulator*>(
        static_cast<intptr_t>(handle)
    );
}

bool initializeAfterBoot(GB_gameboy_t* gb) {
    if (gb == nullptr) {
        return false;
    }

    GB_reset(gb);

    GB_registers_t* registers =
        GB_get_registers(gb);

    if (registers == nullptr) {
        return false;
    }

    registers->af = 0x1180;
    registers->bc = 0x0000;
    registers->de = 0xFF56;
    registers->hl = 0x000D;
    registers->sp = 0xFFFE;
    registers->pc = 0x0100;

    GB_write_memory(gb, 0xFF50, 0x01);

    GB_write_memory(gb, 0xFF40, 0x91);
    GB_write_memory(gb, 0xFF41, 0x00);
    GB_write_memory(gb, 0xFF42, 0x00);
    GB_write_memory(gb, 0xFF43, 0x00);
    GB_write_memory(gb, 0xFF45, 0x00);
    GB_write_memory(gb, 0xFF47, 0xFC);
    GB_write_memory(gb, 0xFF48, 0xFF);
    GB_write_memory(gb, 0xFF49, 0xFF);
    GB_write_memory(gb, 0xFF4A, 0x00);
    GB_write_memory(gb, 0xFF4B, 0x00);

    GB_write_memory(gb, 0xFF4F, 0x00);
    GB_write_memory(gb, 0xFF70, 0x01);

    GB_write_memory(gb, 0xFFFF, 0x00);

    return true;
}

} // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_fiifiitron_NativeEmulator_nativeCreate(
    JNIEnv* env,
    jobject owner
) {
    auto* emulator = new Emulator();

    if (env->GetJavaVM(&emulator->javaVm) != JNI_OK) {
        delete emulator;
        return 0;
    }

    emulator->javaOwner = env->NewGlobalRef(owner);

    if (emulator->javaOwner == nullptr) {
        delete emulator;
        return 0;
    }

    jclass ownerClass = env->GetObjectClass(owner);

    if (ownerClass != nullptr) {
        emulator->serialByteMethod = env->GetMethodID(
            ownerClass,
            "onNativeSerialByte",
            "(I)V"
        );

        emulator->serialBitRequestMethod = env->GetMethodID(
            ownerClass,
            "onNativeSerialBitRequested",
            "(JZ)V"
        );

        env->DeleteLocalRef(ownerClass);
    }

    if (emulator->serialByteMethod == nullptr ||
        emulator->serialBitRequestMethod == nullptr) {
        env->DeleteGlobalRef(emulator->javaOwner);
        delete emulator;
        return 0;
    }

    emulator->gb = GB_init(
        GB_alloc(),
        GB_MODEL_CGB_E
    );

    if (emulator->gb == nullptr) {
        env->DeleteGlobalRef(emulator->javaOwner);
        delete emulator;
        return 0;
    }

    GB_set_user_data(
        emulator->gb,
        emulator
    );

    GB_set_serial_transfer_bit_start_callback(
        emulator->gb,
        observeSerialBit
    );

    GB_set_serial_transfer_bit_end_callback(
        emulator->gb,
        receiveSerialBit
    );

    GB_set_rgb_encode_callback(
        emulator->gb,
        encodePixel
    );

    GB_set_pixels_output(
        emulator->gb,
        emulator->pixels.data()
    );

    GB_set_sample_rate(
        emulator->gb,
        AUDIO_SAMPLE_RATE
    );

    GB_apu_set_sample_callback(
        emulator->gb,
        receiveAudio
    );

    GB_set_turbo_mode(
        emulator->gb,
        false,
        false
    );

    return static_cast<jlong>(
        reinterpret_cast<intptr_t>(emulator)
    );
}

JNIEXPORT void JNICALL
Java_com_fiifiitron_NativeEmulator_nativeDestroy(
    JNIEnv* env,
    jobject,
    jlong handle
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr) {
        return;
    }

    Emulator* peer = nullptr;

    {
        std::lock_guard<std::mutex> lock(
            emulator->coreMutex
        );

        peer = emulator->linkPeer;
        emulator->linkPeer = nullptr;

        if (emulator->gb != nullptr) {
            GB_free(emulator->gb);
            GB_dealloc(emulator->gb);
            emulator->gb = nullptr;
        }
    }

    if (peer != nullptr) {
        std::lock_guard<std::mutex> peerLock(
            peer->coreMutex
        );

        if (peer->linkPeer == emulator) {
            peer->linkPeer = nullptr;
        }
    }

    emulator->serialCondition.notify_all();
    emulator->networkSerialCondition.notify_all();

    if (emulator->javaOwner != nullptr) {
        env->DeleteGlobalRef(emulator->javaOwner);
        emulator->javaOwner = nullptr;
    }

    delete emulator;
}

JNIEXPORT jboolean JNICALL
Java_com_fiifiitron_NativeEmulator_nativeLoadRom(
    JNIEnv* env,
    jobject,
    jlong handle,
    jbyteArray rom
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr || rom == nullptr) {
        return JNI_FALSE;
    }

    const jsize length =
        env->GetArrayLength(rom);

    if (length < 0x150) {
        return JNI_FALSE;
    }

    jbyte* bytes =
        env->GetByteArrayElements(rom, nullptr);

    if (bytes == nullptr) {
        return JNI_FALSE;
    }

    bool success = false;

    {
        std::lock_guard<std::mutex> lock(
            emulator->coreMutex
        );

        if (emulator->gb != nullptr) {
            emulator->romLoaded = false;
            emulator->lastFrameError.store(0);

            emulator->serialTransferCount.store(0);
            emulator->serialByteCount.store(0);
            emulator->serialLastByte.store(0);

            emulator->serialBitCount = 0;
            emulator->serialCurrentByte = 0;
            emulator->networkSerialSequence = 0;
            emulator->networkWaitingSequence = UINT64_MAX;
            emulator->networkResponseReady = false;

            emulator->incomingSerialBit = 0;
            emulator->incomingSerialByte = 0xFF;
            emulator->externalSerialStartSent = false;

            {
                std::lock_guard<std::mutex> serialLock(
                    emulator->serialMutex
                );

                emulator->incomingSerialBytes.clear();
            }

            {
                std::lock_guard<std::mutex> audioLock(
                    emulator->audioMutex
                );

                emulator->audioReadPosition = 0;
                emulator->audioWritePosition = 0;
                emulator->audioFrameCount = 0;
            }

            const auto* romBytes =
                reinterpret_cast<const uint8_t*>(bytes);

            const bool colorCompatible =
                (romBytes[0x143] & 0x80) != 0;

            GB_switch_model_and_reset(
                emulator->gb,
                colorCompatible ? GB_MODEL_CGB_E : GB_MODEL_DMG_B
            );

            if (!colorCompatible) {
                GB_set_palette(
                    emulator->gb,
                    &GB_PALETTE_DMG
                );
            }

            GB_load_rom_from_buffer(
                emulator->gb,
                romBytes,
                static_cast<size_t>(length)
            );

            size_t loadedSize = 0;

            void* loadedRom = GB_get_direct_access(
                emulator->gb,
                GB_DIRECT_ACCESS_ROM,
                &loadedSize,
                nullptr
            );

            if (loadedRom != nullptr &&
                loadedSize >= 0x150) {

                success =
                    initializeAfterBoot(emulator->gb);

                if (success) {
                    emulator->romLoaded = true;
                    emulator->pixels.fill(0xFF000000u);
                }
            }
        }
    }

    env->ReleaseByteArrayElements(
        rom,
        bytes,
        JNI_ABORT
    );

    return success ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL
Java_com_fiifiitron_NativeEmulator_nativeGetBatterySaveSize(
    JNIEnv*,
    jobject,
    jlong handle
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr) {
        return 0;
    }

    std::lock_guard<std::mutex> lock(
        emulator->coreMutex
    );

    if (emulator->gb == nullptr ||
        !emulator->romLoaded) {
        return 0;
    }

    const int size =
        GB_save_battery_size(emulator->gb);

    if (size <= 0) {
        return 0;
    }

    return static_cast<jint>(size);
}

JNIEXPORT jbyteArray JNICALL
Java_com_fiifiitron_NativeEmulator_nativeSaveBattery(
    JNIEnv* env,
    jobject,
    jlong handle
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr) {
        return nullptr;
    }

    std::lock_guard<std::mutex> lock(
        emulator->coreMutex
    );

    if (emulator->gb == nullptr ||
        !emulator->romLoaded) {
        return nullptr;
    }

    const int saveSize =
        GB_save_battery_size(emulator->gb);

    if (saveSize <= 0) {
        return nullptr;
    }

    std::vector<uint8_t> buffer(
        static_cast<size_t>(saveSize)
    );

    const int result =
        GB_save_battery_to_buffer(
            emulator->gb,
            buffer.data(),
            buffer.size()
        );

    if (result != 0) {
        return nullptr;
    }

    jbyteArray javaBuffer =
        env->NewByteArray(
            static_cast<jsize>(buffer.size())
        );

    if (javaBuffer == nullptr) {
        return nullptr;
    }

    env->SetByteArrayRegion(
        javaBuffer,
        0,
        static_cast<jsize>(buffer.size()),
        reinterpret_cast<const jbyte*>(
            buffer.data()
        )
    );

    if (env->ExceptionCheck()) {
        return nullptr;
    }

    return javaBuffer;
}

JNIEXPORT jboolean JNICALL
Java_com_fiifiitron_NativeEmulator_nativeLoadBattery(
    JNIEnv* env,
    jobject,
    jlong handle,
    jbyteArray data
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr || data == nullptr) {
        return JNI_FALSE;
    }

    const jsize length =
        env->GetArrayLength(data);

    if (length <= 0) {
        return JNI_FALSE;
    }

    jbyte* bytes =
        env->GetByteArrayElements(data, nullptr);

    if (bytes == nullptr) {
        return JNI_FALSE;
    }

    bool success = false;

    {
        std::lock_guard<std::mutex> lock(
            emulator->coreMutex
        );

        if (emulator->gb != nullptr &&
            emulator->romLoaded) {

            GB_load_battery_from_buffer(
                emulator->gb,
                reinterpret_cast<const uint8_t*>(bytes),
                static_cast<size_t>(length)
            );

            success = true;
        }
    }

    env->ReleaseByteArrayElements(
        data,
        bytes,
        JNI_ABORT
    );

    return success ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jintArray JNICALL
Java_com_fiifiitron_NativeEmulator_nativeRunFrame(
    JNIEnv* env,
    jobject,
    jlong handle
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr) {
        return nullptr;
    }

    emulator->lastFrameError.store(0);

    std::array<jint, SCREEN_WIDTH * SCREEN_HEIGHT> frame{};

    {
        std::lock_guard<std::mutex> lock(
            emulator->coreMutex
        );

        if (emulator->gb == nullptr) {
            emulator->lastFrameError.store(2);
            return nullptr;
        }

        if (!emulator->romLoaded) {
            emulator->lastFrameError.store(5);
            return nullptr;
        }

        processExternalSerial(emulator);

        GB_run_frame(emulator->gb);

        for (size_t i = 0; i < frame.size(); i++) {
            frame[i] = static_cast<jint>(
                emulator->pixels[i]
            );
        }
    }

    jintArray result =
        env->NewIntArray(
            static_cast<jsize>(frame.size())
        );

    if (result == nullptr) {
        emulator->lastFrameError.store(3);
        return nullptr;
    }

    env->SetIntArrayRegion(
        result,
        0,
        static_cast<jsize>(frame.size()),
        frame.data()
    );

    if (env->ExceptionCheck()) {
        emulator->lastFrameError.store(4);
        return nullptr;
    }

    return result;
}

JNIEXPORT jintArray JNICALL
Java_com_fiifiitron_NativeEmulator_nativeRunLinkedFrames(
    JNIEnv* env,
    jobject,
    jlong firstHandle,
    jlong secondHandle
) {
    Emulator* first = getEmulator(firstHandle);
    Emulator* second = getEmulator(secondHandle);

    if (first == nullptr || second == nullptr || first == second) {
        return nullptr;
    }

    constexpr size_t FRAME_SIZE =
        static_cast<size_t>(SCREEN_WIDTH * SCREEN_HEIGHT);
    constexpr size_t COMBINED_SIZE = FRAME_SIZE * 2;
    constexpr uint64_t MAX_RUN_CALLS = 4000000;

    std::array<jint, COMBINED_SIZE> combined{};

    {
        std::scoped_lock lock(
            first->coreMutex,
            second->coreMutex
        );

        first->lastFrameError.store(0);
        second->lastFrameError.store(0);

        if (first->gb == nullptr || second->gb == nullptr ||
            !first->romLoaded || !second->romLoaded) {
            first->lastFrameError.store(5);
            second->lastFrameError.store(5);
            return nullptr;
        }

        first->linkPeer = second;
        second->linkPeer = first;

        first->linkedVblankOccurred = false;
        second->linkedVblankOccurred = false;
        first->linkBitToSend = true;
        second->linkBitToSend = true;

        GB_set_serial_transfer_bit_start_callback(
            first->gb,
            linkedSerialBitStart
        );
        GB_set_serial_transfer_bit_end_callback(
            first->gb,
            linkedSerialBitEnd
        );
        GB_set_serial_transfer_bit_start_callback(
            second->gb,
            linkedSerialBitStart
        );
        GB_set_serial_transfer_bit_end_callback(
            second->gb,
            linkedSerialBitEnd
        );

        GB_set_vblank_callback(
            first->gb,
            linkedVblankCallback
        );
        GB_set_vblank_callback(
            second->gb,
            linkedVblankCallback
        );

        int64_t delta = 0;
        uint64_t runCalls = 0;

        while ((!first->linkedVblankOccurred ||
                !second->linkedVblankOccurred) &&
               runCalls < MAX_RUN_CALLS) {

            if (delta >= 0) {
                delta -= static_cast<int64_t>(
                    GB_run(first->gb)
                );
            } else {
                delta += static_cast<int64_t>(
                    GB_run(second->gb)
                );
            }

            ++runCalls;
        }

        if (!first->linkedVblankOccurred ||
            !second->linkedVblankOccurred) {
            first->lastFrameError.store(6);
            second->lastFrameError.store(6);
            return nullptr;
        }

        for (size_t i = 0; i < FRAME_SIZE; ++i) {
            combined[i] =
                static_cast<jint>(first->pixels[i]);

            combined[FRAME_SIZE + i] =
                static_cast<jint>(second->pixels[i]);
        }
    }

    jintArray result = env->NewIntArray(
        static_cast<jsize>(COMBINED_SIZE)
    );

    if (result == nullptr) {
        first->lastFrameError.store(3);
        second->lastFrameError.store(3);
        return nullptr;
    }

    env->SetIntArrayRegion(
        result,
        0,
        static_cast<jsize>(COMBINED_SIZE),
        combined.data()
    );

    if (env->ExceptionCheck()) {
        first->lastFrameError.store(4);
        second->lastFrameError.store(4);
        return nullptr;
    }

    return result;
}

JNIEXPORT jint JNICALL
Java_com_fiifiitron_NativeEmulator_nativeGetLastFrameError(
    JNIEnv*,
    jobject,
    jlong handle
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr) {
        return 1;
    }

    return emulator->lastFrameError.load();
}

JNIEXPORT void JNICALL
Java_com_fiifiitron_NativeEmulator_nativeSetButton(
    JNIEnv*,
    jobject,
    jlong handle,
    jint button,
    jboolean pressed
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr) {
        return;
    }

    static const GB_key_t buttons[8] = {
        GB_KEY_RIGHT,
        GB_KEY_LEFT,
        GB_KEY_UP,
        GB_KEY_DOWN,
        GB_KEY_A,
        GB_KEY_B,
        GB_KEY_SELECT,
        GB_KEY_START
    };

    if (button < 0 || button >= 8) {
        return;
    }

    std::lock_guard<std::mutex> lock(
        emulator->coreMutex
    );

    if (emulator->gb != nullptr &&
        emulator->romLoaded) {

        GB_set_key_state(
            emulator->gb,
            buttons[button],
            pressed == JNI_TRUE
        );
    }
}

JNIEXPORT jshortArray JNICALL
Java_com_fiifiitron_NativeEmulator_nativeReadAudio(
    JNIEnv* env,
    jobject,
    jlong handle,
    jint requestedFrames
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr || requestedFrames <= 0) {
        return nullptr;
    }

    const int framesToRequest = std::min(
        std::max(
            requestedFrames,
            AUDIO_MIN_READ_FRAMES
        ),
        AUDIO_BUFFER_FRAMES
    );

    std::array<jshort, AUDIO_BUFFER_FRAMES * 2> output{};

    int framesToRead = 0;

    {
        std::lock_guard<std::mutex> lock(
            emulator->audioMutex
        );

        framesToRead = std::min(
            framesToRequest,
            static_cast<int>(emulator->audioFrameCount)
        );

        for (int i = 0; i < framesToRead; i++) {
            const size_t position =
                emulator->audioReadPosition * 2;

            output[i * 2] =
                emulator->audioBuffer[position];

            output[i * 2 + 1] =
                emulator->audioBuffer[position + 1];

            emulator->audioReadPosition =
                (emulator->audioReadPosition + 1) %
                AUDIO_BUFFER_FRAMES;

            emulator->audioFrameCount--;
        }
    }

    const jsize sampleCount =
        static_cast<jsize>(framesToRead * 2);

    jshortArray result =
        env->NewShortArray(sampleCount);

    if (result == nullptr) {
        return nullptr;
    }

    if (sampleCount > 0) {
        env->SetShortArrayRegion(
            result,
            0,
            sampleCount,
            output.data()
        );
    }

    return result;
}

JNIEXPORT jint JNICALL
Java_com_fiifiitron_NativeEmulator_nativeGetWidth(
    JNIEnv*,
    jobject
) {
    return SCREEN_WIDTH;
}

JNIEXPORT jint JNICALL
Java_com_fiifiitron_NativeEmulator_nativeGetHeight(
    JNIEnv*,
    jobject
) {
    return SCREEN_HEIGHT;
}

JNIEXPORT jboolean JNICALL
Java_com_fiifiitron_NativeEmulator_nativeQueueSerialByte(
    JNIEnv*,
    jobject,
    jlong handle,
    jint value
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr || value < 0 || value > 255) {
        return JNI_FALSE;
    }

    {
        std::lock_guard<std::mutex> lock(
            emulator->serialMutex
        );

        if (emulator->incomingSerialBytes.size() >= 64) {
            emulator->incomingSerialBytes.pop_front();
        }

        emulator->incomingSerialBytes.push_back(
            static_cast<uint8_t>(value)
        );
    }

    emulator->serialCondition.notify_all();

    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_fiifiitron_NativeEmulator_nativeProvideSerialBit(
    JNIEnv*,
    jobject,
    jlong handle,
    jlong sequence,
    jboolean remoteBit
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr || sequence < 0) {
        return;
    }

    {
        std::lock_guard<std::mutex> lock(
            emulator->networkSerialMutex
        );

        if (emulator->networkWaitingSequence !=
            static_cast<uint64_t>(sequence)) {
            return;
        }

        emulator->networkRemoteBit =
            remoteBit == JNI_TRUE;

        emulator->networkResponseReady = true;
    }

    emulator->networkSerialCondition.notify_all();
}

JNIEXPORT jint JNICALL
Java_com_fiifiitron_NativeEmulator_nativeGetSerialTransferCount(
    JNIEnv*,
    jobject,
    jlong handle
) {
    Emulator* emulator = getEmulator(handle);

    return emulator == nullptr
        ? 0
        : emulator->serialTransferCount.load();
}

JNIEXPORT jint JNICALL
Java_com_fiifiitron_NativeEmulator_nativeGetSerialByteCount(
    JNIEnv*,
    jobject,
    jlong handle
) {
    Emulator* emulator = getEmulator(handle);

    return emulator == nullptr
        ? 0
        : emulator->serialByteCount.load();
}

JNIEXPORT jint JNICALL
Java_com_fiifiitron_NativeEmulator_nativeGetLastSerialByte(
    JNIEnv*,
    jobject,
    jlong handle
) {
    Emulator* emulator = getEmulator(handle);

    return emulator == nullptr
        ? -1
        : emulator->serialLastByte.load();
}

// =====================================================
// ACTION REPLAY / GAMESHARK / GAME GENIE
// =====================================================

JNIEXPORT jboolean JNICALL
Java_com_fiifiitron_NativeEmulator_nativeResetCheats(
    JNIEnv*,
    jobject,
    jlong handle
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr) {
        return JNI_FALSE;
    }

    std::lock_guard<std::mutex> lock(
        emulator->coreMutex
    );

    if (emulator->gb == nullptr ||
        !emulator->romLoaded) {
        return JNI_FALSE;
    }

    GB_remove_all_cheats(emulator->gb);

    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_fiifiitron_NativeEmulator_nativeImportCheat(
    JNIEnv* env,
    jobject,
    jlong handle,
    jstring code,
    jstring description,
    jboolean enabled
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr ||
        code == nullptr ||
        description == nullptr) {
        return JNI_FALSE;
    }

    const char* codeChars =
        env->GetStringUTFChars(code, nullptr);

    if (codeChars == nullptr) {
        return JNI_FALSE;
    }

    const char* descriptionChars =
        env->GetStringUTFChars(description, nullptr);

    if (descriptionChars == nullptr) {
        env->ReleaseStringUTFChars(code, codeChars);
        return JNI_FALSE;
    }

    bool success = false;

    {
        std::lock_guard<std::mutex> lock(
            emulator->coreMutex
        );

        if (emulator->gb != nullptr &&
            emulator->romLoaded) {

            const GB_cheat_t* imported =
                GB_import_cheat(
                    emulator->gb,
                    codeChars,
                    descriptionChars,
                    enabled == JNI_TRUE
                );

            success = imported != nullptr;
        }
    }

    env->ReleaseStringUTFChars(code, codeChars);

    env->ReleaseStringUTFChars(
        description,
        descriptionChars
    );

    return success ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_fiifiitron_NativeEmulator_nativeSetCheatsEnabled(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean enabled
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr) {
        return JNI_FALSE;
    }

    std::lock_guard<std::mutex> lock(
        emulator->coreMutex
    );

    if (emulator->gb == nullptr ||
        !emulator->romLoaded) {
        return JNI_FALSE;
    }

    GB_set_cheats_enabled(
        emulator->gb,
        enabled == JNI_TRUE
    );

    return JNI_TRUE;
}

} // extern "C"
