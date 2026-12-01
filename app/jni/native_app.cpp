#include <jni.h>
#include <string>
#include <android/log.h>
#include <cstdio>
#include <ctime>

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "native_app", __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "native_app", __VA_ARGS__)

static std::string g_logFile = "";

static void writeLogFile(const char* message) {
    const char* path = g_logFile.empty() ? "/storage/emulated/0/Alogchan/log.txt" : g_logFile.c_str();
    FILE* f = fopen(path, "a");
    if (f) {
        time_t now = time(nullptr);
        char timestamp[32];
        strftime(timestamp, sizeof(timestamp), "%Y-%m-%d %H:%M:%S", localtime(&now));
        fprintf(f, "[%s] %s\n", timestamp, message);
        fclose(f);
        LOGI("Log ditulis ke %s: %s", path, message);
    } else {
        LOGE("Gagal membuka file log: %s", path);
    }
}

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* reserved) {
    return JNI_VERSION_1_6;
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_testapp_MainActivity_nativeInitLogPath(
        JNIEnv* env,
        jobject /* this */,
        jstring path) {
    const char* p = env->GetStringUTFChars(path, nullptr);
    if (p) {
        g_logFile = p;
        env->ReleaseStringUTFChars(path, p);
        LOGI("Log path disetel ke: %s", g_logFile.c_str());
        writeLogFile("=== Sistem logging native siap ===");
    }
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_testapp_MainActivity_stringFromJNI(
        JNIEnv* env,
        jobject /* this */) {
    LOGI("native_app dipanggil dari Java");
    writeLogFile("Memanggil stringFromJNI dari native");
    std::string hello = "Halo dari kode native (C++) via NDK r27!";
    writeLogFile("stringFromJNI selesai dikembalikan ke Java (sukses)");
    return env->NewStringUTF(hello.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_testapp_MainActivity_nativeLogToFile(
        JNIEnv* env,
        jobject /* this */,
        jstring message) {
    const char* msg = env->GetStringUTFChars(message, nullptr);
    if (msg) {
        LOGI("Log ke file: %s", msg);
        writeLogFile(msg);
        env->ReleaseStringUTFChars(message, msg);
    }
}
