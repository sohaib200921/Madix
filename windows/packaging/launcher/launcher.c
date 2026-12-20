/*
 * مشغّل Madix Nexus على ويندوز.
 * يشغّل جافا المرفقة (runtime) داخل نفس العملية، فتظهر النافذة في شريط المهام
 * ومدير المهام باسم التطبيق وأيقونته، لا باسم جافا.
 *
 * التخطيط بعد التثبيت:
 *   Madix Nexus.exe
 *   runtime\        جافا 21 (Temurin JRE)
 *   app\*.jar       التطبيق ومكتباته
 *   app\jvm.cfg     خيارات جافا، سطر لكل خيار (اختياري)
 */
#define WIN32_LEAN_AND_MEAN
#ifndef UNICODE
#define UNICODE
#endif
#ifndef _UNICODE
#define _UNICODE
#endif
#include <windows.h>
#include <shellapi.h>
#include <stdio.h>
#include <stdlib.h>
#include <wchar.h>
#include "jni.h"

#define MAIN_CLASS "com/madixnexus/desktop/MainKt"
#define MAX_OPTS 64

typedef jint (JNICALL *CreateJavaVM_t)(JavaVM **, void **, void *);

static wchar_t g_dir[MAX_PATH * 2];
static int g_argc;
static wchar_t **g_argv;
static int g_exit = 0;

static void fail(const wchar_t *what, DWORD code) {
    wchar_t msg[1024];
    swprintf(msg, 1024,
             L"تعذّر تشغيل Madix Nexus.\n\n%ls\n\nرمز الخطأ: %lu\n\nأعد تثبيت التطبيق إذا تكرر ذلك.",
             what, (unsigned long)code);
    MessageBoxW(NULL, msg, L"Madix Nexus", MB_OK | MB_ICONERROR | MB_RTLREADING | MB_RIGHT);
}

/* مسار بترميز النظام لخيارات جافا؛ إذا فيه أحرف لا يمثلها الترميز نستعمل الاسم القصير */
static char *to_option_path(const wchar_t *path) {
    BOOL lossy = FALSE;
    int n = WideCharToMultiByte(CP_ACP, WC_NO_BEST_FIT_CHARS, path, -1, NULL, 0, NULL, &lossy);
    if (n > 0 && !lossy) {
        char *out = (char *)malloc(n);
        WideCharToMultiByte(CP_ACP, WC_NO_BEST_FIT_CHARS, path, -1, out, n, NULL, NULL);
        return out;
    }
    wchar_t shortp[MAX_PATH * 2];
    DWORD len = GetShortPathNameW(path, shortp, MAX_PATH * 2);
    const wchar_t *use = (len > 0 && len < MAX_PATH * 2) ? shortp : path;
    n = WideCharToMultiByte(CP_ACP, 0, use, -1, NULL, 0, NULL, NULL);
    char *out = (char *)malloc(n > 0 ? n : 1);
    if (n > 0) WideCharToMultiByte(CP_ACP, 0, use, -1, out, n, NULL, NULL); else out[0] = 0;
    return out;
}

/* كل ملفات app\*.jar مرتبة أبجديًا ومفصولة بـ ; */
static char *build_classpath(void) {
    wchar_t pattern[MAX_PATH * 2];
    swprintf(pattern, MAX_PATH * 2, L"%ls\\app\\*.jar", g_dir);
    WIN32_FIND_DATAW fd;
    HANDLE h = FindFirstFileW(pattern, &fd);
    if (h == INVALID_HANDLE_VALUE) return NULL;
    size_t cap = 1 << 16, len = 0;
    char *cp = (char *)malloc(cap);
    cp[0] = 0;
    do {
        if (fd.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) continue;
        wchar_t full[MAX_PATH * 2];
        swprintf(full, MAX_PATH * 2, L"%ls\\app\\%ls", g_dir, fd.cFileName);
        char *p = to_option_path(full);
        size_t pl = strlen(p);
        if (len + pl + 2 > cap) { cap = (len + pl + 2) * 2; cp = (char *)realloc(cp, cap); }
        if (len) cp[len++] = ';';
        memcpy(cp + len, p, pl + 1);
        len += pl;
        free(p);
    } while (FindNextFileW(h, &fd));
    FindClose(h);
    return len ? cp : NULL;
}

static int read_cfg(char **opts, int max) {
    wchar_t path[MAX_PATH * 2];
    swprintf(path, MAX_PATH * 2, L"%ls\\app\\jvm.cfg", g_dir);
    FILE *f = _wfopen(path, L"rb");
    if (!f) return 0;
    int n = 0;
    char line[2048];
    while (n < max && fgets(line, sizeof line, f)) {
        size_t l = strlen(line);
        while (l && (line[l - 1] == '\n' || line[l - 1] == '\r' || line[l - 1] == ' ')) line[--l] = 0;
        char *s = line;
        if (l >= 3 && (unsigned char)s[0] == 0xEF && (unsigned char)s[1] == 0xBB && (unsigned char)s[2] == 0xBF) s += 3;
        if (!*s || *s == '#') continue;
        opts[n++] = _strdup(s);
    }
    fclose(f);
    return n;
}

static void preload(const wchar_t *bin, const wchar_t *name) {
    wchar_t p[MAX_PATH * 2];
    swprintf(p, MAX_PATH * 2, L"%ls\\%ls", bin, name);
    if (GetFileAttributesW(p) != INVALID_FILE_ATTRIBUTES) LoadLibraryW(p);
}

static DWORD WINAPI run_java(LPVOID unused) {
    (void)unused;
    wchar_t bin[MAX_PATH * 2], jvm[MAX_PATH * 2];
    swprintf(bin, MAX_PATH * 2, L"%ls\\runtime\\bin", g_dir);
    swprintf(jvm, MAX_PATH * 2, L"%ls\\server\\jvm.dll", bin);

    /* مكتبات فيجوال سي المرفقة مع جافا، حتى لو مش مثبتة على الجهاز */
    preload(bin, L"vcruntime140.dll");
    preload(bin, L"vcruntime140_1.dll");
    preload(bin, L"msvcp140.dll");
    SetDllDirectoryW(bin);

    HMODULE lib = LoadLibraryW(jvm);
    if (!lib) { fail(L"ملفات جافا المرفقة غير موجودة أو تالفة.", GetLastError()); g_exit = 1; return 1; }
    CreateJavaVM_t create = (CreateJavaVM_t)(void *)GetProcAddress(lib, "JNI_CreateJavaVM");
    if (!create) { fail(L"ملفات جافا المرفقة تالفة.", GetLastError()); g_exit = 1; return 1; }

    char *cp = build_classpath();
    if (!cp) { fail(L"ملفات التطبيق غير موجودة.", ERROR_FILE_NOT_FOUND); g_exit = 1; return 1; }

    JavaVMOption options[MAX_OPTS];
    int n = 0;
    size_t cpl = strlen(cp) + 32;
    char *cpopt = (char *)malloc(cpl);
    snprintf(cpopt, cpl, "-Djava.class.path=%s", cp);
    options[n++].optionString = cpopt;
    options[n++].optionString = "-Dsun.java.launcher=MadixNexus";
    char *cfg[MAX_OPTS - 4];
    int c = read_cfg(cfg, MAX_OPTS - 4);
    for (int i = 0; i < c; i++) options[n++].optionString = cfg[i];
    for (int i = 0; i < n; i++) options[i].extraInfo = NULL;

    JavaVMInitArgs args;
    args.version = JNI_VERSION_1_8;
    args.nOptions = n;
    args.options = options;
    args.ignoreUnrecognized = JNI_TRUE;

    JavaVM *vm = NULL;
    JNIEnv *env = NULL;
    jint rc = create(&vm, (void **)&env, &args);
    if (rc != JNI_OK) { fail(L"تعذّر تشغيل جافا المرفقة.", (DWORD)rc); g_exit = 1; return 1; }

    jclass mainClass = (*env)->FindClass(env, MAIN_CLASS);
    if (!mainClass) {
        (*env)->ExceptionDescribe(env);
        fail(L"ملفات التطبيق تالفة.", 2);
        g_exit = 1;
        (*vm)->DestroyJavaVM(vm);
        return 1;
    }
    jmethodID mainMethod = (*env)->GetStaticMethodID(env, mainClass, "main", "([Ljava/lang/String;)V");
    if (!mainMethod) {
        (*env)->ExceptionDescribe(env);
        fail(L"ملفات التطبيق تالفة.", 3);
        g_exit = 1;
        (*vm)->DestroyJavaVM(vm);
        return 1;
    }

    jclass stringClass = (*env)->FindClass(env, "java/lang/String");
    int count = g_argc > 1 ? g_argc - 1 : 0;
    jobjectArray jargs = (*env)->NewObjectArray(env, count, stringClass, NULL);
    for (int i = 0; i < count; i++) {
        const wchar_t *a = g_argv[i + 1];
        jstring s = (*env)->NewString(env, (const jchar *)a, (jsize)wcslen(a));
        (*env)->SetObjectArrayElement(env, jargs, i, s);
    }

    (*env)->CallStaticVoidMethod(env, mainClass, mainMethod, jargs);
    if ((*env)->ExceptionCheck(env)) {
        (*env)->ExceptionDescribe(env);
        g_exit = 1;
    }
    /* ينتظر انتهاء خيوط التطبيق ثم يغلق */
    (*vm)->DetachCurrentThread(vm);
    (*vm)->DestroyJavaVM(vm);
    return 0;
}

int WINAPI wWinMain(HINSTANCE inst, HINSTANCE prev, PWSTR cmd, int show) {
    (void)inst; (void)prev; (void)cmd; (void)show;

    DWORD len = GetModuleFileNameW(NULL, g_dir, MAX_PATH * 2);
    if (len == 0 || len >= MAX_PATH * 2) { fail(L"مسار التطبيق غير صالح.", GetLastError()); return 1; }
    wchar_t *slash = wcsrchr(g_dir, L'\\');
    if (slash) *slash = 0;

    g_argv = CommandLineToArgvW(GetCommandLineW(), &g_argc);

    /* خيط بمكدّس كبير كما يفعل مشغّل جافا الرسمي */
    HANDLE t = CreateThread(NULL, 8 * 1024 * 1024, run_java, NULL, STACK_SIZE_PARAM_IS_A_RESERVATION, NULL);
    if (!t) { fail(L"تعذّر بدء التطبيق.", GetLastError()); return 1; }
    WaitForSingleObject(t, INFINITE);
    CloseHandle(t);
    if (g_argv) LocalFree(g_argv);
    return g_exit;
}
