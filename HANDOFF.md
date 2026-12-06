# تسليم العمل: تطبيق MADIX NEXUS للأندرويد

هذا الملف لجلسة Claude التي تستلم العمل من جلسة سابقة. اقرأه كاملاً قبل أي خطوة، ونفّذه كما هو.

## 0. البداية (بالترتيب)

1. **الفرع:** ابدأ من فرع العمل الحالي، وارفع شغلك على الفرع المخصص لجلستك فقط. لا تكتب على `main`، ولا تفتح Pull Request إلا إذا طلبه المستخدم.
   ```bash
   git fetch origin ccr-07618ce5-41a088
   git checkout -B <فرع-جلستك> FETCH_HEAD
   ```
2. **أدوات أندرويد:** شغّل `dev/android-sdk.sh`. يحتاج أن تسمح شبكة البيئة بـ `dl.google.com` ومدراء الحزم. السكربت يكتب `android/local.properties`، وهذا الملف لا يُرفع أبداً.
3. **الخادم التجريبي:** شغّل `dev/local-server.sh setup` مرة واحدة. بعد إعادة تشغيل الحاوية يكفي `dev/local-server.sh start`. رمز دخول جديد للمالك: `dev/local-server.sh token`.
   - واجهة التطبيق: `http://127.0.0.1:8090/galaxy-net/api/app/v1` مع ترويسة `Authorization: Bearer <token>`.
   - الدخول: `owner1` / `Owner12345` على شبكة `galaxy-net`، وهي التي تحمل كل البيانات التجريبية.
   - جهاز MikroTik التجريبي اسمه «مختبر MADIX»، ويتصل بمحاكي RouterOS في `dev/ros_mock.py` على المنفذ 18728.
   - محاكي المساعد في `dev/ai_mock.py` على المنفذ 8099.
4. **تحقق أن كل شيء سليم:** تأكد أن البناء والاختبارات تنجح (القسم 4) قبل أي تعديل.
5. **التواصل:** ردّ على المستخدم بالعربي دائماً، بلهجة بسيطة ورسائل قصيرة، وأعطه تحديثاً قصيراً كل فترة.
6. **سجل التسليم:** بعد كل رفع، أضف سطراً في «سجل التسليم» آخر هذا الملف.

## 1. ما يريده المستخدم (قواعد ثابتة)

### المطلوب
- تطبيق أندرويد أصلي بلغة Kotlin و Jetpack Compose لنظام إدارة الشبكة MADIX NEXUS (نظام PHP).
- **لا يفتح الموقع ولا يضمّنه أبداً.** كل شيء مبني أصلياً.
- **الاستثناء الوحيد (بطلب المستخدم): إنشاء الحسابات من الموقع فقط.** لا تسجيل داخل التطبيق؛ رابط «أنشئ حساباً» تحت بطاقة الدخول يفتح `BuildConfig.SIGNUP_URL` = `https://madix.org/signup` في متصفح الهاتف (`Launch.web`).
- **اسم المنتج يُكتب «Madix Nexus» بهذا الشكل حرفياً** (لا `MADIX NEXUS`) في كل ما يظهر للمستخدم: الدخول، حول التطبيق، ملصق السنة، واسم التطبيق في المشغّل.
- **تذييل المنتج فوق الشريط السفلي** بطلب المستخدم، ونصه كما هو حرفياً: `Products  Madix  |  by Sohaib Qudeih` (`DockFooter` في `ui/shell/Dock.kt`). شاشات التبويبات تترك `dockClearance()` أسفل محتواها.
- الخادم مدمج في التطبيق: `BuildConfig.SERVER_URL` = `https://madix.kozow.com/NEXUS`، والمستخدم لا يكتب عنوان خادم. يوجد لوح مخفي لتغيير الخادم بضغطة مطوّلة على شعار شاشة الدخول.
- الدخول باسم المستخدم وكلمة المرور، وتفعيل البصمة من الإعدادات.
- كل ميزات الموقع موجودة في التطبيق، وبمستوى مثله أو أفضل.
- تصميم أنيق وسلس وغير تقليدي، مع شاشة إقلاع بسيطة.
- **الوضع الفاتح هو الافتراضي، وبشكل جميل** (اكتمل: تصميم «مخطط هندسي نهاري»، انظر «أنماط مهمة»).
- لا شيء تقليدي في التصميم.

### النصوص
- لا نصوص إرشادية أو تعليمات في الواجهة، والشكل رسمي وجميل.
- **لكن التحذيرات المهمة تبقى**، مثل: الفحص العميق للكابل يفصل المنفذ، وجهاز PoE يعيد التشغيل، وتأكيدات الحذف.

### الجودة
- صفر مشاكل: بناء بلا أخطاء ولا تحذيرات، واختبارات ناجحة، وفحص الاستيرادات غير المستخدمة، وفحص المحارف الخفية قبل كل commit (القسم 4).

### الخصوصية والأمان
- لا تُرفع هذه الملفات أبداً: `local.properties`، `signing.properties`، مفاتيح التوقيع، `config/config.php`.
- لا أسماء أشخاص حقيقية في بيانات الاختبار؛ استعمل «مدير النظام».
- لا يُكتب بريد المستخدم أو بياناته في أي مكان.
- لا تعطّل التحقق من TLS.

### Commits
- لا تكتب معرّفات النماذج في الكود أو رسائل الـ commit.
- اتبع سطور النَّسب (attribution) التي يعطيك إياها نظام جلستك.

## 2. بنية المستودع

| المسار | المحتوى |
|---|---|
| `android/` | التطبيق: حزمة `com.madixnexus.android`، minSdk 26، targetSdk 36، compileSdk 37.2، AGP 9.5.3، Kotlin 2.5.0، Compose BOM 2026.12.00 |
| `madix-mobile-api.patch` | كل تعديلات الخادم لواجهة التطبيق كسلسلة `git am` فوق حزمة المثبّت (baseline 2026.12.05-8b28fb16) |
| `madix-nexus-vps.sh` | مثبّت الخادم وفيه الحزمة مضمّنة بعد السطر `__MADIX_PAYLOAD_BELOW__`. يجب إعادة بنائه في النهاية بالخادم المعدّل (المهمة 7) |
| `madix-fixes.patch` | إصلاحات قديمة للموقع |
| `dev/` | أدوات التطوير: الخادم المحلي، المحاكيات، البيانات التجريبية، فحص الاستيرادات |

### بنية التطبيق
المسار: `android/app/src/main/java/com/madixnexus/android`

**`core/`**
- `Format.kt` فيه `Fmt`:
  - `int(Number?)`، `ltr(s)`، `date`، `dateTime`.
  - `ago(s)` يعيد: «الآن»، «منذ N د»، «أمس hh:mm»...
- `Json.kt` فيه `AppJson`: ignoreUnknownKeys، explicitNulls=false، coerceInputValues، isLenient.
- `Auth.kt`، `AppLock.kt`، `Biometric.kt`.
- `NightMode.kt`: يزامن الوضع الليلي للتطبيق في النظام مع الثيم (أندرويد 12+) فتطابق شاشة الإقلاع الثيم؛ النشاط فيه `configChanges="uiMode"`.
- `net/Api.kt`: OkHttp مع مهلات اتصال 15 ث، وقراءة 45 ث، ومكالمة 90 ث.
- `store/SessionStore.kt`: الجلسة والثيم عبر DataStore. `ThemeMode` = System, Light, Dark, Black.
- `store/Vault.kt`: Keystore.

**`data/`**
- `Models.kt` و `NetModels.kt`: نماذج kotlinx-serialization.
- `Repo.kt`: كل نداءات الواجهة. للقراءة `get<T>("path", query)`، وللأوامر `act("path", body)` الذي يعيد `ActionResult`.

**`ui/`**
- `App.kt`: الـ NavHost وكل المسارات.
- `State.kt`:
  - `LocalApp` و `Throwable.friendly()`.
  - `Load(data, loading, error)` مع `.refreshing`.
  - `rememberLoader(key){}` يعيد `(State<Load<T>>, Loader<T>)`. اللودر مربوط بـ ViewModel، فالمفتاح المختلف يعني لودراً جديداً. يدعم `loader.refresh(silent)` و `loader.patch{}`.
  - `RefreshOnReturn{}`.
- `nav/Routes.kt`: مسارات آمنة النوع، و `routeFor(url)` لتحويل روابط البحث والتنبيهات إلى شاشات أصلية.
- `components/`:
  - `Scaffold.kt`:
    - `Screen(title, subtitle, actions, refreshing, onRefresh, ...){ LazyListScope }`.
    - `loaded(load, retry, skeleton, skeletonHeight){ d -> }`.
    - `rememberRunner()` يعطي `run(key, success, onUndo, onError, onDone){ ActionResult }`، و `fetch`، و `err(field)`، و `isBusy`.
  - `Surfaces.kt`: `Backdrop`، `Glass(onClick, padding, tint)`، `IconOrb`، `StatusDot`، `Tag(onHero)`، `SectionTitle`، `InfoRow`، `InfoCard`، `Hairline`، و `Modifier.softShadow(shape, tint)` لظل الفاتح الناعم.
  - `Daylight.kt`: `Blueprint(sky, grid, glow)` طبقة خلفية الفاتح: سماء، توهّجات، شبكة مخطط تتلاشى مع علامات «+»، وحبيبات.
  - `Controls.kt`: `Button(tone = Brand/Neutral/Danger/Success)`، `RoundIcon`، `Field`، `Modifier.pressable`.
  - `Inputs.kt`: `ChoiceRow`، `ToggleRow`، `Stepper`، `UnitField`، ووحدات `TimeUnits`/`DataUnits`/`RateUnits` مع `splitRate`/`joinRate` (10M ⇄ "10" + "M").
  - `Rows.kt`: `StatTile`، `ActionChip`، و `Status.router(c, status)`.
  - `Feedback.kt`: `Confirm`، `Sheet`، `EmptyState`، `ErrorState`، `Skeleton`.
  - أيضاً: `Charts.kt`، `Export.kt`، `Location.kt`، `Days.kt`، `Constellation.kt`.
- `icons/Lucide`: أيقونات Lucide. لا توجد أيقونة Navigation.
- `theme/Theme.kt`:
  - `Palette`: Dark، Black، Light. الألوان: bg, surface, surfaceHigh, stroke, text, textDim, textFaint, primary, accent, success, warning, danger, info, violet, glow.
  - `Type`: hero, display, title, heading, number, body, bodyStrong, label, caption, mono.
  - `MadixTheme(mode)` يفرض RTL، و `hex(value, fallback)`.
- `shell/`: `Main.kt` و `Dock.kt`، وهو الشريط السفلي.
- `screens/`: admin، assistant، auth، cards، home، more، network، ops، sales، settings، subs.

### أنماط مهمة
- **تصميم وحدة جديدة:** الوحدة تُفتح من «المزيد» في `more/More.kt` بالشرط `s.can("<perm>") && s.has("<feature>")`.
  - مفاتيح الميزات تأتي من `MobileController::FEATURES` في الخادم.
  - الصلاحيات هي صلاحيات الموقع نفسها.
- **لوحات داخلية:** `Panel(icon, title, trailing){}` موجودة في `screens/cards/Generate.kt`.
- **أدوات إدارة الكروت** في `screens/cards/AdminKit.kt`: `CouponShape(at)` شكل التذكرة بثقبين جانبيين، `ColorSwatches`، `MultiChip`، `RouterScope` (كل أجهزة MikroTik أو أجهزة محددة)، و `seconds()`/`bytes()` لمعاينة الحدود. وفي `Categories.kt`: `CategoryTicket` (تُستعمل للمعاينة الحية في النموذج)، وفي `Import.kt`: `ShortFields` لخيارات الأرقام المختصرة.
- **نماذج قابلة للاختبار:** كل ViewModel نموذج في إدارة الكروت فيه `fill(values)` و `body()`؛ الشاشة ترسل `vm.body()`، واختبار `data/CardAdminFlowTest` يرسل الشيء نفسه للخادم المحلي ويتحقق أن الحفظ دون تعديل لا يغيّر أي قيمة.
- **رفع الملفات:** `ApiClient.upload(path, fields, Upload(field, name, mime, bytes))` بـ multipart، واختيار الملف بـ `ActivityResultContracts.OpenDocument` (مثال: `screens/cards/Import.kt`، حد 10 ميغابايت كالخادم).
- **مساعدات حزمة network الداخلية:** `Banner`، `DotLabel`، `Figures`، `MiniAction`، `CodeBox`، `matches()`.
- **الوضع الفاتح:** كل لون من `Theme.c`، ولا ألوان مكتوبة يدوياً إلا ما يخص الداكن داخل `if (c.dark)`. البطاقات `Glass` تأخذ الظل والحافة المتدرجة تلقائياً. الوسم فوق خلفية ملوّنة (hero) يأخذ `onHero = true`.
- **النص العربي:** لا `letterSpacing` سالب في أي نمط؛ minikin لا يطبّقه على العربية المتصلة لكن Compose يحسبه في العرض فتنكسر الكلمة («الشبك» ثم «ة»). يحرسه `TypeTest`. للأرقام والعناوين التي قد تطول استعمل `autoSize = TextAutoSize.StepBased(...)` بدل القص.

## 3. واجهة الخادم للتطبيق (PHP)

### الشيفرة والقواعد
- الشيفرة في `/srv/madix`، وهي مستودع git: commit الأساس ثم commits التعديلات.
- المسارات تحت `/{slug}/api/app/v1` في `app/routes.php`، كتلة «تطبيق الجوال».
- تسجيل مسار: `$r->get($v . '/x', [Controller::class, 'm'], $app('perm'))`.
- ردود القراءة: `json_response([...])`.
- الأوامر تعيد عبر `Router::forApp` الشكل `{ok, message, redirect, undo?, level?}`، والأخطاء 422 مع `errors`.
- أعِد استعمال متحكمات الموقع حيث أمكن، مثل `CableController`.

### بعد أي تعديل على الخادم
1. سجّل التعديل كـ commit في `/srv/madix`.
2. أعد تصدير الباتش:
   ```bash
   base=$(git -C /srv/madix rev-list --max-parents=0 HEAD)
   git -C /srv/madix format-patch --stdout "$base"..HEAD > madix-mobile-api.patch
   ```
3. تأكد أنه ينطبق نظيفاً على نسخة جديدة:
   ```bash
   MADIX_DIR=/srv/madix-t MADIX_PORT=8091 MADIX_DB=mnxt dev/local-server.sh setup
   ```
   بعد التأكد احذف النسخة: أوقف الخادم على 8091، واحذف قواعد `mnxt_*`، واحذف `/srv/madix-t`.

### نسخة جديدة من المثبّت
إن نزلت نسخة أحدث من `madix-nexus-vps.sh` على فرع آخر: ادمج ذلك الفرع، ثم في `/srv/madix` أنشئ commit أساس جديداً بلا أب من حزمة المثبّت الجديد (فهرس مؤقت + `git commit-tree`)، وانقل التعديلات فوقه بـ `git rebase --onto <الأساس-الجديد> <الأساس-القديم> master`، ثم أعد تصدير الباتش وتحقق منه كما في الأعلى.

### لقطات الردود للاختبارات
- تُحفظ في `android/app/src/test/resources/fixtures/net/`.
- نظّف الأسماء الحقيقية منها قبل الحفظ.

## 4. البناء والفحوص (قبل كل commit)

```bash
cd android
# 1) البناء: لا أخطاء ولا تحذيرات
./gradlew :app:compileDebugKotlin --max-workers=2 --no-configuration-cache -q > /tmp/compile.log 2>&1; echo "EXIT $?"; grep -E "^e:|^w:" /tmp/compile.log
# 2) كل الاختبارات (النتائج في app/build/test-results/testDebugUnitTest)
./gradlew :app:testDebugUnitTest --max-workers=2 --no-configuration-cache -q
# 3) لقطات الشاشة، والصور تخرج في app/build/shots/
./gradlew :app:recordRoborazziDebug --tests "com.madixnexus.android.ui.shots.CableShots" --max-workers=2 --no-configuration-cache -q
# 3ب) جولة على 65 شاشة بالفاتح والداكن من الخادم المحلي (تُتخطى إن لم يعمل). الصور في app/build/shots/tour/<light|dark>/
#     و truncated.txt فيها كل نص مقطوع بنقاط، ويجب أن يكون فارغاً. لشاشات بعينها: TOUR_ONLY=home,cards
#     تنبيه: الصور لا تُكتب إلا بمهمة recordRoborazziDebug؛ testDebugUnitTest يشغّل الجولة دون حفظ صور
./gradlew :app:recordRoborazziDebug --tests "com.madixnexus.android.ui.shots.TourShots" --max-workers=2 --no-configuration-cache -q
cd ..
# 4) الاستيرادات: ترتيب نمط Android Studio، ثم كشف غير المستخدم (يجب ألا يطبع شيئاً)
python3 dev/sort_imports.py <ملفات.kt>
python3 dev/unused_imports.py <ملفات.kt>
# 5) لا محارف اتجاه خفية في الشيفرة
python3 -c "import re,glob;b=re.compile('[\\u200b-\\u200f\\u202a-\\u202e\\u2066-\\u2069\\ufeff]');print([f for f in glob.glob('android/app/src/**/*.kt',recursive=True) if b.search(open(f,encoding='utf-8').read())])"
```

### اختبارات اللقطات
- مثال جاهز: `ui/shots/CableShots.kt`.
- الإعداد: `@Config(sdk = [35], qualifiers = "w400dp-h2600dp-xxhdpi", application = android.app.Application::class)`. الـ application العادي يتجاوز `MadixApp` الذي يحتاج AndroidKeyStore.
- انظر إلى الصور فعلاً قبل أن تحكم على التصميم.
- **دخول اختبارات التكامل:** عبر `LocalServer.signIn(app)` في `app/src/test/java/com/madixnexus/android/LocalServer.kt`، ومعه `LocalServer.up()`.
  - السبب: الخادم يقبل 30 محاولة دخول كل 10 دقائق من العنوان نفسه.
  - الجلسة واحدة لكل الاختبارات، محفوظة في `app/build/local-server-session.json`، ولا تُطلب جديدة إلا إن رفضها الخادم.
  - لا تستدعِ `auth.login` في اختبار جديد.
- اختبار التكامل `data/CardAdminFlowTest.kt` يعمل مقابل الخادم المحلي (يُتخطى إن لم يعمل) ويضيف في كل تشغيل دفعة استيراد صغيرة وعملية مزامنة سرعة إلى قاعدة التجربة؛ هذا مقصود، والواجهة يجب أن تعرض الأسماء الطويلة دون قص.

### مطبّات معروفة
- **أداة الكتابة تحوّل `\uXXXX` إلى محارف حقيقية:** لعزل الاتجاه استعمل `Fmt.ltr(...)`، ولا تكتب المحارف بنفسك.
- **دوال @Composable داخل `LazyListScope`:** لا تُستدعى مباشرة، ضعها داخل `item {}`.
- **`Runner.run` و `fetch`:** يرجعان فوراً إذا كان هناك عمل جارٍ. للتحديث المتكرر استعمل عدّاداً مع `LaunchedEffect`.
- **مفاتيح LazyColumn:** يجب أن تكون فريدة؛ استعمل `distinctBy`.
- **القياس الذاتي:** لا تضع `BoxWithConstraints` ولا `LazyRow` داخل صف يُقاس بـ `IntrinsicSize`، فهذا يسبب انهياراً.
- **ردود الخادم:** دائماً `ok` + بيانات، والنماذج بقيم افتراضية حتى لا يكسرها حقل ناقص.
- **كشف النص المقصوص في الجولة:** بالنقاط فقط (`isLineEllipsized`). جرّبتُ `hasVisualOverflow` و `multiParagraph.didExceedMaxLines` تحت Robolectric، فعلّما على كل النصوص تقريباً. النص المقصوص بلا نقاط يُكشف بالنظر إلى الصور، مثل شرائح بطاقة جهاز MikroTik، وقد صارت `FlowRow`.
- **«محاولات كثيرة» من الخادم المحلي:** نافذة الدخول ثابتة لعشر دقائق، في جدول `throttle` في `mnx_platform`. وقت النافذة بتوقيت Asia/Gaza، وMariaDB بتوقيت UTC. انتظر حتى تنتهي.
- **Maven Central يرد 429:** إن رفض تنزيل `org.robolectric:nativeruntime-dist-compat` (حد الطلبات)، يمكن، بموافقة المستخدم، إضافة سكربت init في `~/.gradle/init.d/` خارج المستودع يجلب هذا الملف وحده من مرآة Google الرسمية `https://maven-central.storage-download.googleapis.com/maven2/` عبر `exclusiveContent`. لا يُرفع هذا السكربت.

## 5. المهام المتبقية (بالترتيب)

### المهمة 1: الوضع الفاتح (اكتملت)
- الفاتح افتراضي، خلفية `Blueprint`، ظل ناعم للبطاقات، الدخول والقفل يتبعان الثيم، شاشة الإقلاع تطابق الثيم، والجولة على 44 شاشة نظيفة بالوضعين.

### المهمة 2: إدارة الكروت (اكتملت)
- الخادم: `MobileCardsController` (الفئات كاملة بأعدادها ونموذجها، الحسابات الخاصة، الاستيراد مع المعاينة، مختصر الأرقام، إعدادات الأقسام الثلاثة) والأوامر تمر بمتحكمات الموقع نفسها. مفاتيح الميزات: `cards_admin` و `module_settings`.
- التطبيق: الفئات تذاكر ملوّنة بمخزونها وطيف المخزون، نموذج فئة بمعاينة حية وترتيب، الحسابات الخاصة (قائمة بعدادات الوقت والبيانات وتفعيل/إيقاف مباشر، ونموذج كامل)، استيراد من ملف Excel/CSV/TXT أو لصق مع جدول معاينة وتحديد الأعمدة، مختصر الأرقام (نسبة التغطية، بحث، تخصيص وإزالة)، وإعدادات الكروت والمشتركين.
- `ModuleSettingsR("hotspot")` جاهزة لصفحة Hot Spot في المهمة 3.

### المهمة 3: صفحات Hot Spot والإعدادات (#17) — اكتملت
**الخادم:** في الباتش، commits «Hot Spot hub, login log, ads and login page; Telegram bot; outage, system settings and backups; server status»، و«download single files and login.html of the custom Hot Spot page»، و«MikroTik count per area and the area id of each router».

**التطبيق:**
- **Hot Spot:**
  - `HotspotScreen` للربط، و `LoginLogScreen` لسجل الدخول.
  - `HotspotAdsScreen` و `AdFormScreen` للإعلانات.
  - `ModuleSettingsR("hotspot")` للإعدادات.
- **صفحة الدخول** `hotspot/LoginPage.kt` (`LoginPageScreen(tab)`):
  - **الصفحة الجاهزة** (`ReadyPageModel`):
    - التصميم.
    - اللون: لون التصميم، أو 8 ألوان، أو لون مخصص بلوحة وحقل HEX.
    - الخط، وبيانات الشبكة، والصور.
    - زر الدفع، والبطاقات، والإعلانات.
    - معاينة أصلية `PagePreview` ومقياسا الحجم.
  - **صفحتي** (`CustomPageModel`):
    - الرفع: ملفات، أو مجلد كامل عبر `Picked.tree`. الدفعات مثل الموقع (`pageBatches`)، ويُحدَّد جذر المجلد بـ `pageRoot`.
    - القراءة من MikroTik.
    - شرائح الفحص.
    - الملفات: تنزيل وحذف، والحزمة الأصلية والمربوطة.
    - المحدِّدات مع «مكان الإعلانات».
  - **الأجهزة:** حالة آخر نشر، والنشر والاسترجاع عبر `RoutersSheet` ثم `JobR`.
- **الإدارة:**
  - تيليجرام وروابطه.
  - إعدادات النظام بأقسامها، والنسخ الاحتياطي.
  - حالة الخادم: للمالك، على الخادم غير المنصة.
  - إعدادات الانقطاعات، من زر في شاشة الانقطاعات.
- **التوصيل:**
  - كل المسارات في `App.kt`.
  - في `More.kt`: مجموعة «Hot Spot» ومداخل الإدارة، كلها حسب الصلاحية والميزة.
  - روابط `routeFor`: hotspot/*، telegram، settings?tab=، server، outages/settings، subscribers/settings، routers?area=، subscribers?area=.
- **المناطق:**
  - عدد أجهزة MikroTik في كل منطقة كالموقع، وشريحته تفتح `RoutersR(area)`.
  - البطاقة تفتح المشتركين لمن يملك `subscribers.view`، وإلا التعديل.
- **التنزيل:** `Api.download()` يقبل صفحة HTML مرفقة للتنزيل، مثل login.html.
- **الاختبارات:**
  - `ui/hotspot/LoginPageTest`: الدفعات، وجذر المجلد، والألوان، وحقول الحفظ.
  - `data/LoginPageFlowTest`: تكامل مع الخادم المحلي.
  - إدخالات `RoutesTest`.
  - 65 شاشة في الجولة.
  - لقطة الخادم غير مضمّنة، لأن النسخة المحلية منصة فيرد `/server` بـ 404.

### المهمة 4: ميزات المنصة (#13) — التالية (درستُ الموقع، ولم يُكتب شيء بعد)
- **الشروط:** الثلاثة على نسخة المنصة فقط، داخل `if (\App\Core\Platform::enabled())` في `app/routes.php`. الخادم المحلي منصة، فتعمل عليه.
- **ما ينقص:** لا واجهة لها في تطبيق الجوال بعد.
  - المقترح متحكم جديد `MobilePlatformController`.
  - مفاتيح ميزات: `inbox` (حين `InboxController::available()`)، و `support` و `billing` (حين المنصة مفعّلة والشبكة معروفة).
- **رسائل المشتركين** (`InboxController`، صلاحية `subscribers.messages`):
  - **القائمة:**
    - فلاتر: waiting «بانتظار ردك»، و open «المفتوحة»، و all «الكل». الافتراضي waiting إن وُجد منها.
    - 30 في الصفحة، والاسم من `subscribers` حسب `subscriber_id`.
    - الشارات: بانتظار ردك، معك، مع فريق المنصة، مغلقة، مع المساعد الآلي. وعدد غير المقروء.
  - **المحادثة:**
    - الرسائل من `platform_bot_messages`، وأدوارها user وbot وstaff وnote.
    - التحديث بـ `AdminBotController::pollData($chat, $after, true, true)`.
    - الرد بـ `BotAgent::staffReply($chat, $body, $name, 'network')`، حتى 4000 حرف.
    - استلام المحادثة أو إعادتها للمساعد: `mode` بقيمة human أو bot. والإغلاق: `close`.
    - تحذير واتساب يبقى (مهم): «مرّ أكثر من 24 ساعة على آخر رسالة منه…» حين `last_inbound_at` أقدم من يوم.
    - المشترك يُعرف من `BotAgent::meta($chat)['id']['subs']`: باقته، حالته، انتهاؤه، والمستحق عليه.
- **الدعم** (`SupportController`، صلاحية `support.use`):
  - القائمة: آخر 100 تذكرة، مع شارة «رد جديد» من `tenant_unread`.
  - تذكرة جديدة: العنوان 160، والتصنيف من `Support::CATEGORIES`، والتفاصيل 5000.
  - المحادثة: `Support::thread`، و«الدعم» لرسائل admin.
  - الرد، والإغلاق بتأكيد «إغلاق التذكرة؟». الحالات من `Support::STATUS`.
- **الاشتراك** (`BillingController`، صلاحية `billing.manage`):
  - **الحالة:**
    - المرحلة من `Tenant::phase`: ok، grace، readonly، blocked. وتاريخ الانتهاء والأيام المتبقية.
    - شارة «طلب بانتظار الموافقة».
    - رابط واتساب المنصة من `platform.whatsapp_intl`، يُفتح في واتساب.
  - **الباقات:** `Billing::plans(true)` بسعرها ومدتها (`Billing::monthsLabel`)، وسطور `planLimits` و `planFeatures`، و«باقتك الحالية» و«الأكثر طلباً».
  - **طلب التحويل:**
    - الحقول: `plan_id`، `periods` من 1 إلى 12، `amount`، `bank_account_id`، `reference` 80، `sender_name` 120، `note` 255.
    - ملف `receipt` بصيغة صورة أو PDF، ويُرسل multipart.
    - الحسابات البنكية من `Billing::banks()`، مع نسخ الرقم.
  - **طلباتي:** حالاتها من `Billing::TRANSFER_STATUS`، وصورة التحويل من `/billing/receipt/{id}`.
  - **الفواتير:** `tenant_payments`. صفحة الموقع HTML (`platform/invoice` مع `Billing::invoice($id)`)؛ في التطبيق تُعرض أصلياً أو تصير PDF.
  - **بريد الفواتير:** `email`.

### المهمة 5: الطباعة والتصدير (#14)
- طباعة الكروت: قوالب الموقع تتحول إلى PDF أصلي.
- تصدير Excel وCSV حيث ينقص.

### المهمة 6: الفحوص النهائية (#6)
- اختبارات إضافية وفحص Lint.
- لقطات Roborazzi لكل الشاشات الرئيسية بالفاتح والداكن.

### المهمة 7: الإصدار (#7)
1. **نسخة APK موقّعة:**
   - التوقيع من متغيرات البيئة: `MADIX_KEYSTORE`، `MADIX_KEYSTORE_PASSWORD`، `MADIX_KEY_ALIAS`، `MADIX_KEY_PASSWORD`.
   - أو من ملف `android/signing.properties`، ولا يُرفع.
   - المفتاح يُطلب من المستخدم أو يُنشأ له خارج المستودع.
2. **إعادة بناء `madix-nexus-vps.sh` بالخادم المعدّل:**
   - الحزمة tar.gz من `/srv/madix` المعدّل، بدون `.git` وبدون `config/config.php`.
   - تُكتب base64 بعد سطر `__MADIX_PAYLOAD_BELOW__`.
   - حدّث `MADIX_VERSION`، وهو الآن `2026.12.05-8b28fb16`، وحدّث `PAYLOAD_SHA256`.
3. **README عربي** لطريقة التثبيت والتطبيق.
4. **الرفع النهائي** وتقرير عربي للمستخدم.

## 6. ما اكتمل

- الدخول بكلمة المرور والبصمة، القفل، اختيار الشبكة، والتحقق الثنائي.
- الرئيسية.
- البحث الشامل، والمساعد الذكي مع أوامره.
- **الكروت:** القائمة، التفاصيل، التوليد، المراقبة، الدفعات، والاستعلام.
- **إدارة الكروت:** الفئات (إضافة وتعديل وحذف وترتيب ومزامنة)، الحسابات الخاصة، الاستيراد، مختصر الأرقام، وإعدادات الكروت والمشتركين.
- **المشتركون:** المشتركون مع الموقع على الخريطة، الباقات، والمناطق.
- **المبيعات:** المبيعات، الموزعون، وبيع جديد.
- **الشبكة:**
  - إدارة MikroTik: إضافة، تعديل، معالج الربط، و16 قسماً حياً.
  - المتصلون، وسجل الجلسات.
  - الخريطة، والأبراج والمواقع.
  - الأنفاق الآمنة.
  - الطاقة، والانقطاعات.
  - الاستهلاك، والأجهزة.
  - فحص الكابلات.
- **التشغيل:** التقارير والحصاد السنوي، التنبيهات، الصيانة، المصاريف، المخزون، والرسائل القصيرة وإعداداتها.
- **Hot Spot:** الربط، سجل الدخول، الإعلانات، الإعدادات، ومصمم صفحة الدخول (الجاهزة وصفحتي والنشر).
- **الإدارة:** الموظفون، السجل، المهام الخلفية، بوت تيليجرام، إعدادات النظام، النسخ الاحتياطي، وحالة الخادم.
- الإعدادات والحساب والأمان.
- **الوضع الفاتح الافتراضي** بتصميم «مخطط هندسي نهاري»، مع ثيم يتبعه الدخول والقفل وشاشة الإقلاع.

نسبة الإنجاز التقريبية عند التسليم: 86%.

## 7. سجل التسليم

| التاريخ | الجلسة | آخر commit | ملاحظات |
|---|---|---|---|
| 2026-12-06 | الأولى (فرع `ccr-07618ce5-41a088`) | `448e167` | اكتمل فحص الكابلات وأدوات التطوير وهذا الملف. التالي: المهمة 1 (الوضع الفاتح) |
| 2026-12-06 | الثانية (فرع `claude/android-app-continuation-jcfx15`) | `8585228` | اكتملت المهمة 1 (الوضع الفاتح) مع جولة لقطات لـ 44 شاشة واختبار التفاف النص العربي. التالي: نقل تعديلات الخادم فوق 2026.12.05-8b28fb16 ثم المهمة 2 |
| 2026-12-06 | الثانية | `7abc5fc` | دمج المثبّت 2026.12.05-8b28fb16 (صفحات الخصوصية وتشخيص واتساب)، ونقل باتش الخادم فوقه والتحقق منه على نسخة نظيفة. التالي: المهمة 2 |
| 2026-12-06 | الثانية | `7b24022` | اكتملت المهمة 2 (إدارة الكروت: الفئات، الحسابات الخاصة، الاستيراد، مختصر الأرقام، إعدادات الأقسام) مع اختبار تكامل مقابل الخادم المحلي وجولة 52 شاشة. التالي: المهمة 3 |
| 2026-12-06 | الثانية | `fdb10b9` | تذييل المنتج فوق الشريط السفلي (`b5b67c3`)، وإنشاء الحسابات من الموقع فقط عبر رابط في شاشة الدخول يفتح madix.org/signup في المتصفح. التالي: إكمال المهمة 3 (شاشات الهوت سبوت ثم تيليغرام والإعدادات والنسخ الاحتياطي وحالة الخادم) |
| 2026-12-06 | الثانية | `1bb409d` | اسم المنتج «Madix Nexus» كما يكتبه المستخدم، وتصميم أرتب لشاشة الدخول (اسم بوزنين وتدرّج يسري، بطاقة بحافة مضيئة، توزيع متوازن للمسافات). التالي: إكمال المهمة 3 |
| 2026-12-06 | الثانية | `2e3349d` | المهمة 3 قيد العمل (~60%): شاشات Hot Spot (الربط، سجل الدخول، الإعلانات ونموذجها، معاينة الصفحة الجاهزة)، تيليجرام، إعدادات الانقطاعات، إعدادات النظام، النسخ الاحتياطي، وحالة الخادم. تُبنى بلا أخطاء و36 اختباراً ناجحة، لكنها غير موصولة بعد. التالي: `LoginPageScreen` ثم التوصيل والاختبارات (التفاصيل في قسم المهمة 3) |
| 2026-12-06 | الثالثة (فرع `ccr-07618ce5-41a088`) | `d5ffa9b` | اكتملت المهمة 3: مصمم صفحة الدخول (الجاهزة وصفحتي والنشر)، وتوصيل كل الشاشات الجديدة، والمناطق مع عدد أجهزة MikroTik. الاختبارات 46/46 ناجحة بدخول واحد مشترك (`LocalServer`). التالي: المهمة 4 (الملاحظات في قسمها). ابدأ من فرع `ccr-07618ce5-41a088` |
