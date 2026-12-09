#include <jni.h>
#ifdef HAS_MIRAGE
#include "cactus.h"
#include <android/asset_manager.h>
#include <android/asset_manager_jni.h>
#include <cstring>
#include <vector>
#endif

extern "C" JNIEXPORT jboolean JNICALL
Java_com_pratik_imagetap_MirageFallback_load(JNIEnv* env, jclass, jobject assets) {
#ifdef HAS_MIRAGE
    if (cactus_models() & CACTUS_VISION) return JNI_TRUE;
    AAsset* asset = AAssetManager_open(AAssetManager_fromJava(env, assets), "mirage.cact", AASSET_MODE_BUFFER);
    if (!asset) return JNI_FALSE;
    auto bytes = static_cast<const unsigned char*>(AAsset_getBuffer(asset));
    bool ok = bytes && cactus_load(bytes, AAsset_getLength64(asset)) >= 0 && (cactus_models() & CACTUS_VISION);
    AAsset_close(asset);
    return ok;
#else
    return JNI_FALSE;
#endif
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_pratik_imagetap_MirageFallback_describe(JNIEnv* env, jclass, jbyteArray pixels, jint w, jint h) {
#ifdef HAS_MIRAGE
    if (!pixels || w <= 0 || h <= 0 || 3LL*w*h != env->GetArrayLength(pixels)) return nullptr;
    jbyte* rgb = env->GetByteArrayElements(pixels, nullptr);
    if (!rgb) return nullptr;
    std::vector<char> out(256*1024);
    int rc = cactus_describe(reinterpret_cast<unsigned char*>(rgb), w, h,
        R"({"sections":["text","objects"],"fields":["bbox","score"],"max_objects":48,"max_text_lines":64})",
        nullptr, nullptr, out.data(), out.size());
    env->ReleaseByteArrayElements(pixels, rgb, JNI_ABORT);
    if (rc < 0) return nullptr;
    size_t length = strnlen(out.data(), out.size());
    if (length == out.size()) return nullptr;
    auto result = env->NewByteArray(length);
    if (result) env->SetByteArrayRegion(result, 0, length, reinterpret_cast<const jbyte*>(out.data()));
    return result;
#else
    return nullptr;
#endif
}
