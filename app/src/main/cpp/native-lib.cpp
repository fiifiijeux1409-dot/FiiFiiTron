
#include <jni.h>
#include <cstdint>
#include <cstdlib>
#include <array>
#include <vector>
#include <mutex>
#include <algorithm>
#include <atomic>

#include <sameboy/gb.h>

namespace {

constexpr int SCREEN_WIDTH = 160;
constexpr int SCREEN_HEIGHT = 144;
constexpr int AUDIO_SAMPLE_RATE = 48000;
constexpr int AUDIO_BUFFER_FRAMES = 16384;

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

    // Diagnostics passifs du bus série.
    std::atomic<int> serialTransferCount{0};
    std::atomic<int> serialByteCount{0};
    std::atomic<int> serialLastByte{0};

    int serialBitCount = 0;
    uint8_t serialCurrentByte = 0;

    bool romLoaded = false;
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

// Observation passive des bits série.
// Aucun bit reçu ou envoyé n'est modifié ici.
void observeSerialBit(
    GB_gameboy_t* gb,
    bool bitToSend
) {
    auto* emulator =
        static_cast<Emulator*>(GB_get_user_data(gb));

    if (emulator == nullptr) {
        return;
    }

    // SameBoy remet serial_count à zéro au début
    // de chaque nouveau transfert.
    if (gb->serial_count == 0) {
        emulator->serialBitCount = 0;
        emulator->serialCurrentByte = 0;

        emulator->serialTransferCount.fetch_add(1);
    }

    emulator->serialCurrentByte =
        static_cast<uint8_t>(
            (emulator->serialCurrentByte << 1) |
            (bitToSend ? 1 : 0)
        );

    emulator->serialBitCount++;

    // Un octet complet contient huit bits.
    if (emulator->serialBitCount == 8) {
        emulator->serialLastByte.store(
            static_cast<int>(emulator->serialCurrentByte)
        );

        emulator->serialByteCount.fetch_add(1);

        emulator->serialBitCount = 0;
        emulator->serialCurrentByte = 0;
    }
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

/*
 * Démarrage logiciel Game Boy Color.
 *
 * En l'absence de BIOS externe, on place directement
 * le processeur dans son état de sortie du démarrage.
 */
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

    // Désactiver la zone BIOS.
    GB_write_memory(gb, 0xFF50, 0x01);

    // État vidéo initial.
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

    // Banques mémoire Game Boy Color.
    GB_write_memory(gb, 0xFF4F, 0x00);
    GB_write_memory(gb, 0xFF70, 0x01);

    // Interruptions désactivées au départ.
    GB_write_memory(gb, 0xFFFF, 0x00);

    return true;
}

} // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_fiifiitron_NativeEmulator_nativeCreate(
    JNIEnv*,
    jobject
) {
    auto* emulator = new Emulator();

    emulator->gb = GB_init(
        GB_alloc(),
        GB_MODEL_CGB_E
    );

    if (emulator->gb == nullptr) {
        delete emulator;
        return 0;
    }

    GB_set_user_data(
        emulator->gb,
        emulator
    );

    // Activation de l'observation passive du bus série.
    GB_set_serial_transfer_bit_start_callback(
        emulator->gb,
        observeSerialBit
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
    JNIEnv*,
    jobject,
    jlong handle
) {
    Emulator* emulator = getEmulator(handle);

    if (emulator == nullptr) {
        return;
    }

    {
        std::lock_guard<std::mutex> lock(
            emulator->coreMutex
        );

        if (emulator->gb != nullptr) {
            GB_free(emulator->gb);
            GB_dealloc(emulator->gb);
            emulator->gb = nullptr;
        }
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

            {
                std::lock_guard<std::mutex> audioLock(
                    emulator->audioMutex
                );

                emulator->audioReadPosition = 0;
                emulator->audioWritePosition = 0;
                emulator->audioFrameCount = 0;
            }

            GB_load_rom_from_buffer(
                emulator->gb,
                reinterpret_cast<const uint8_t*>(bytes),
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

    const jsize sampleCount =
        static_cast<jsize>(
            std::min(
                requestedFrames,
                AUDIO_BUFFER_FRAMES
            ) * 2
        );

    std::array<jshort, AUDIO_BUFFER_FRAMES * 2> output{};

    {
        std::lock_guard<std::mutex> lock(
            emulator->audioMutex
        );

        const int framesToRead = std::min(
            static_cast<int>(sampleCount / 2),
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

    jshortArray result =
        env->NewShortArray(sampleCount);

    if (result == nullptr) {
        return nullptr;
    }

    env->SetShortArrayRegion(
        result,
        0,
        sampleCount,
        output.data()
    );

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

// Diagnostics série accessibles depuis Kotlin.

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

} // extern "C"
