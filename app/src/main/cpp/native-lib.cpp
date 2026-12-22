
#include <jni.h>
#include <string>

extern "C"
JNIEXPORT jstring JNICALL
Java_com_leonard_localai_MainActivity_nativeGetStatus(
        JNIEnv* env,
        jobject /* this */) {

    std::string status =
        "LOCAL AI is initialized. "
        "GGUF inference engine integration is pending.";

    return env->NewStringUTF(status.c_str());
}
