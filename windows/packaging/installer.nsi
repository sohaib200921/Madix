; مثبّت Madix Nexus لويندوز (64 بت)
; يُبنى من packaging/build-windows.sh: makensis -DVERSION=... -DSTAGE=... -DOUT=... installer.nsi

Unicode true
ManifestDPIAware true
SetCompressor /SOLID lzma
RequestExecutionLevel admin

!include "MUI2.nsh"
!include "x64.nsh"
!include "LogicLib.nsh"
!include "FileFunc.nsh"

!ifndef VERSION
  !error "VERSION مطلوب"
!endif
!ifndef STAGE
  !error "STAGE مطلوب"
!endif
!ifndef OUT
  !define OUT "MadixNexus-Setup-${VERSION}.exe"
!endif

!define APP "Madix Nexus"
!define EXE "Madix Nexus.exe"
!define UNKEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\MadixNexus"
!define DATA "$LOCALAPPDATA\Madix Nexus"

Name "${APP}"
OutFile "${OUT}"
InstallDir "$PROGRAMFILES64\${APP}"
InstallDirRegKey HKLM "${UNKEY}" "InstallLocation"
BrandingText "${APP} ${VERSION}"

VIProductVersion "${VERSION}.0"
VIAddVersionKey /LANG=1033 "ProductName" "${APP}"
VIAddVersionKey /LANG=1033 "CompanyName" "Madix"
VIAddVersionKey /LANG=1033 "LegalCopyright" "© Madix"
VIAddVersionKey /LANG=1033 "FileDescription" "${APP} Setup"
VIAddVersionKey /LANG=1033 "FileVersion" "${VERSION}"
VIAddVersionKey /LANG=1033 "ProductVersion" "${VERSION}"

!define MUI_ICON "${STAGE}\..\madix.ico"
!define MUI_UNICON "${STAGE}\..\madix.ico"
!define MUI_ABORTWARNING
!define MUI_FINISHPAGE_RUN
!define MUI_FINISHPAGE_RUN_FUNCTION LaunchApp

!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH

!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES

!insertmacro MUI_LANGUAGE "Arabic"

Function .onInit
  ${IfNot} ${RunningX64}
    MessageBox MB_OK|MB_ICONSTOP|MB_RTLREADING "يحتاج ${APP} إلى ويندوز 64 بت."
    Abort
  ${EndIf}
  SetRegView 64
  SetShellVarContext all
FunctionEnd

Function un.onInit
  SetRegView 64
  SetShellVarContext all
FunctionEnd

; التشغيل بعد التثبيت بصلاحيات المستخدم العادية لا صلاحيات المسؤول
Function LaunchApp
  Exec '"$WINDIR\explorer.exe" "$INSTDIR\${EXE}"'
FunctionEnd

; لا يكمل التثبيت أو الإزالة والتطبيق مفتوح: ملف التشغيل المفتوح لا يُفتح للكتابة
!macro WaitClosed UN
Function ${UN}WaitClosed
  ${If} ${FileExists} "$INSTDIR\${EXE}"
  retry:
    ClearErrors
    FileOpen $0 "$INSTDIR\${EXE}" a
    ${If} ${Errors}
      MessageBox MB_RETRYCANCEL|MB_ICONEXCLAMATION|MB_RTLREADING "${APP} مفتوح. أغلقه ثم اضغط إعادة المحاولة." /SD IDCANCEL IDRETRY retry
      Abort
    ${EndIf}
    FileClose $0
  ${EndIf}
FunctionEnd
!macroend
!insertmacro WaitClosed ""
!insertmacro WaitClosed "un."

Section "Install"
  Call WaitClosed
  SetOutPath "$INSTDIR"

  ; الإصدار القديم يُحذف أولاً: التطبيق يحمّل كل ملفات app\*.jar
  RMDir /r "$INSTDIR\app"
  RMDir /r "$INSTDIR\runtime"

  File "${STAGE}\${EXE}"
  File /r "${STAGE}\app"
  File /r "${STAGE}\runtime"
  WriteUninstaller "$INSTDIR\uninstall.exe"

  CreateShortCut "$SMPROGRAMS\${APP}.lnk" "$INSTDIR\${EXE}" "" "$INSTDIR\${EXE}" 0
  CreateShortCut "$DESKTOP\${APP}.lnk" "$INSTDIR\${EXE}" "" "$INSTDIR\${EXE}" 0

  WriteRegStr HKLM "${UNKEY}" "DisplayName" "${APP}"
  WriteRegStr HKLM "${UNKEY}" "DisplayVersion" "${VERSION}"
  WriteRegStr HKLM "${UNKEY}" "Publisher" "Madix"
  WriteRegStr HKLM "${UNKEY}" "DisplayIcon" "$INSTDIR\${EXE},0"
  WriteRegStr HKLM "${UNKEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKLM "${UNKEY}" "UninstallString" '"$INSTDIR\uninstall.exe"'
  WriteRegStr HKLM "${UNKEY}" "QuietUninstallString" '"$INSTDIR\uninstall.exe" /S'
  WriteRegDWORD HKLM "${UNKEY}" "NoModify" 1
  WriteRegDWORD HKLM "${UNKEY}" "NoRepair" 1
  ${GetSize} "$INSTDIR" "/S=0K" $0 $1 $2
  IntFmt $0 "0x%08X" $0
  WriteRegDWORD HKLM "${UNKEY}" "EstimatedSize" "$0"
SectionEnd

Section "Uninstall"
  Call un.WaitClosed
  Delete "$SMPROGRAMS\${APP}.lnk"
  Delete "$DESKTOP\${APP}.lnk"
  RMDir /r "$INSTDIR\app"
  RMDir /r "$INSTDIR\runtime"
  Delete "$INSTDIR\${EXE}"
  Delete "$INSTDIR\uninstall.exe"
  RMDir "$INSTDIR"
  DeleteRegKey HKLM "${UNKEY}"

  ; بيانات الدخول والإعدادات تبقى إلا إذا طلب المستخدم حذفها
  SetShellVarContext current
  ${If} ${FileExists} "${DATA}\*.*"
    MessageBox MB_YESNO|MB_DEFBUTTON2|MB_ICONQUESTION|MB_RTLREADING "حذف بيانات الدخول والإعدادات المحفوظة على هذا الجهاز أيضًا؟" /SD IDNO IDNO keep
    RMDir /r "${DATA}"
  keep:
  ${EndIf}
SectionEnd
