# 24/7 Recorder — מצב הפרויקט (קרא אותי ראשון בכל שיחה)

עודכן: 2026-07-22 · שלב: פאזה א׳, מיילסטון 1 נמסר.

## מה זה
אפליקציית אנדרואיד Kotlin native שמקליטה 24/7 עם buffer מתגלגל, VAD, חזרה אחורה,
שמירה לארכיון, ומילת קוד אישית (בהמשך). אפיון מלא: `docs/אפיון-פאזה-א-מסכים-ומודל-נתונים.md`
+ ההכרעות ב-`docs/תוספת-אפיון-ארכיטקטורה-ופיתוח.md`.

## החלטות נעולות
- Kotlin native (לא RN). UI: Views קלאסיים (לא Compose) — לצמצום סיכון קומפילציה בלי מהדר מקומי.
- אחסון פאזה א׳: WAV PCM 16k מאחורי `Encoder`-interface. שדרוג ל-AAC/Opus = מיילסטון הבא, בלי לגעת בשאר.
- שליטה בקלוד לא נבנית מחדש — מילת הקוד רק תעביר טקסט לערוץ הקיים (Desktop Remote/Cowork). סעיף 12 מקוצר.
- מילת קוד = מודל אישי מאומן על קול אלעד → "חור מוכן", דורש הקלטות במכשיר (לא ניתן headless).
- build: GitHub Actions `build-24-7-recorder.yml`, release tag `recorder247-latest`, קובץ `Recorder247.apk`.
- package: com.recorder247. סוד proxy מוזרק ב-build (placeholder __APP_SECRET__ ב-net/ProxyClient.kt, secret APP_SHARED_SECRET).

## מה בנוי (מיילסטון 1 — נמסר, עבר 2 סוכני ביקורת סטטית, קומפילציה בפועל תאומת ב-Actions)
- מנוע אודיו: RecorderService (FGS microphone) + AudioCaptureEngine (AudioRecord 16k) + RingBufferManager (buffer מתגלגל, prune לפי retention) + WavIo.
- VAD אנרגטי (EnergyVad) — קטע 60ש שקט לגמרי נזרק.
- מסך בית: סטטוס, עוצמת קול חי, buffer זמין, Pause/Resume, "שמור רגע", מעבר ל-Timeline.
- מסך Timeline: scrubber על ה-buffer, קפיצות −15ש/−1ד/−5ד, "נגן מכאן", שמירת דקה/5/30 אחרונות לארכיון.
- בקרת פרטיות בסיסית: Pause עוצר הקלטה מיידית (מנוע נעצר). WakeLock לרציפות. BootReceiver להפעלה אחרי אתחול.
- ProxyClient מוכן (transcribe/parse/summarize) — לא מחובר עדיין ל-UI.
- TalkRatioMeter placeholder (מחזיר -1 עד ש-Enrollment קיים).

## הצעד הבא כדי לראות APK
1. git commit + push של תיקיית apps (elad-cmd/elad-apps) — Actions יבנה אוטומטית.
2. לוודא שה-secret APP_SHARED_SECRET מוגדר ברפו (משותף עם Transcribe).
3. ה-APK יתפרסם ב-Release `recorder247-latest` כ-Recorder247.apk.

## מה נשאר בפאזה א׳ (מיילסטונים הבאים, לבנות על בסיס ירוק)
- מסך פרטיות מלא: retention slider, מחיקת טווח, מחק הכל, אזורים חסויים.
- מסך ארכיון (רשימת קטעים שמורים + נגן + מחיקה/שיתוף).
- חיבור תמלול/סיכום ל-UI (ProxyClient) + 2 נקודות-קצה חדשות ב-transcribe-proxy: parse-command, summarize-range.
- Enrollment (מסך אשף) + מד יחס-דיבור אמיתי (דורש speaker embedding — sherpa-onnx).
- שדרוג VAD/speaker ל-sherpa-onnx מאחורי ה-interfaces הקיימים.
- מילת קוד אישית (KwsEngine) — התשתית קיימת, האימון דורש את קול אלעד במכשיר.

## סיכון פתוח
קומפילציה לא אומתה מקומית (אין Android SDK בסביבת הענן — dl.google.com חסום). אימות = ריצת ה-Actions הראשונה.
אם הבנייה נכשלת, השגיאה כמעט בוודאי ב-Gradle/תלות ולא בקוד (עבר ביקורת).
