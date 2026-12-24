#include <jni.h>
#include <cstdint>
#include <cstring>
#include <cstdlib>
#include <cstdio>
#include <string>
#include <atomic>
#include <fcntl.h>
#include <unistd.h>
#include <signal.h>
#include <sys/mman.h>
#include <sys/stat.h>
#include <sys/wait.h>
#include <android/log.h>
#include "integrity.h"

#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "CVIX", __VA_ARGS__)

static constexpr size_t MAX_READ = 64 * 1024;

struct Shm {
    std::atomic<int> cmd;
    std::atomic<int> done;
    uint64_t addr;
    uint32_t size;
    int32_t  result;
    uint8_t  data[MAX_READ];
};

static Shm*  g_shm   = nullptr;
static pid_t g_child = -1;
static int   g_fd    = -1;

extern "C" {

JNIEXPORT jboolean JNICALL
Java_tn_cvix_menu_Native_checkCert(JNIEnv* env, jclass, jstring actual) {
    if (kExpectedCertSha256[0] == '0') return JNI_TRUE;
    const char* a = env->GetStringUTFChars(actual, nullptr);
    bool ok = ct_equal(a, kExpectedCertSha256, 64);
    env->ReleaseStringUTFChars(actual, a);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL
Java_tn_cvix_menu_Native_integrityFlags(JNIEnv*, jclass) {
    int f = 0;
    if (FILE* fp = fopen("/proc/self/status", "r")) {
        char l[256];
        while (fgets(l, sizeof l, fp))
            if (!strncmp(l, "TracerPid:", 10) && atoi(l + 10) != 0) f |= 1;
        fclose(fp);
    }
    if (FILE* fp = fopen("/proc/self/maps", "r")) {
        char l[512];
        while (fgets(l, sizeof l, fp))
            if (strstr(l, "frida") || strstr(l, "gum-js-loop") || strstr(l, "gadget")) f |= 2;
        fclose(fp);
    }
    if (access("/system/bin/su", F_OK) == 0 || access("/system/xbin/su", F_OK) == 0) f |= 4;
    return f;
}

JNIEXPORT jint JNICALL
Java_tn_cvix_menu_Native_startDaemon(JNIEnv* env, jclass, jint pid,
                                     jstring shmPath, jstring helperPath) {
    if (g_shm) return 0;

    const char* sp = env->GetStringUTFChars(shmPath, nullptr);
    const char* hp = env->GetStringUTFChars(helperPath, nullptr);

    g_fd = open(sp, O_RDWR | O_CREAT, 0666);
    if (g_fd < 0) {
        env->ReleaseStringUTFChars(shmPath, sp);
        env->ReleaseStringUTFChars(helperPath, hp);
        return -1;
    }
    ftruncate(g_fd, sizeof(Shm));

    g_shm = (Shm*)mmap(nullptr, sizeof(Shm), PROT_READ | PROT_WRITE, MAP_SHARED, g_fd, 0);
    if (g_shm == MAP_FAILED) {
        g_shm = nullptr; close(g_fd); g_fd = -1;
        env->ReleaseStringUTFChars(shmPath, sp);
        env->ReleaseStringUTFChars(helperPath, hp);
        return -2;
    }
    g_shm->cmd.store(0);
    g_shm->done.store(0);
    g_shm->result = -9;

    if (system((std::string("chmod 755 ") + hp).c_str()) != 0) LOG("chmod failed");

    g_child = fork();
    if (g_child == 0) {
        execlp("su", "su", "-c",
               (std::string(hp) + " " + std::to_string(pid) + " " + sp).c_str(),
               (char*)nullptr);
        _exit(127);
    }
    if (g_child < 0) { g_child = -1; return -4; }

    for (int i = 0; i < 120 && !g_shm->done.load(); i++) usleep(50000);
    int r = g_shm->result;
    env->ReleaseStringUTFChars(shmPath, sp);
    env->ReleaseStringUTFChars(helperPath, hp);

    if (r != 0) {
        if (g_child > 0) { kill(g_child, SIGKILL); waitpid(g_child, nullptr, 0); g_child = -1; }
        munmap(g_shm, sizeof(Shm)); g_shm = nullptr;
        close(g_fd); g_fd = -1;
        return -3;
    }
    return 0;
}

JNIEXPORT jbyteArray JNICALL
Java_tn_cvix_menu_Native_read(JNIEnv* env, jclass, jlong addr, jint size) {
    if (!g_shm || size <= 0 || size > (jint)MAX_READ) return nullptr;

    for (int i = 0; i < 200 && g_shm->cmd.load() != 0; i++) usleep(100);

    g_shm->addr = (uint64_t)addr;
    g_shm->size = (uint32_t)size;
    g_shm->done.store(0);
    g_shm->cmd.store(1, std::memory_order_release);

    for (int i = 0; i < 400 && !g_shm->done.load(); i++) usleep(200);
    if (g_shm->result <= 0) return nullptr;

    jbyteArray out = env->NewByteArray(g_shm->result);
    if (!out) return nullptr;
    env->SetByteArrayRegion(out, 0, g_shm->result, (jbyte*)g_shm->data);
    return out;
}

JNIEXPORT void JNICALL Java_tn_cvix_menu_Native_stop(JNIEnv*, jclass) {
    if (!g_shm) return;
    g_shm->cmd.store(2);
    if (g_child > 0) {
        usleep(200000);
        kill(g_child, SIGKILL);
        waitpid(g_child, nullptr, 0);
        g_child = -1;
    }
    munmap(g_shm, sizeof(Shm));
    g_shm = nullptr;
    if (g_fd >= 0) { close(g_fd); g_fd = -1; }
}
}
