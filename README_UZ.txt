JARVIS NATIVE ANDROID — APK 2.0

Bu loyiha HTML-to-APK Builder o'rniga Android WebView + native Android nutq tizimidan foydalanadi.

TUZATISHLAR:
- Android SpeechRecognizer orqali mikrofon / o'zbekcha nutqni tanish.
- Android TextToSpeech orqali ovoz chiqarish (telefon til paketida mavjud tillar).
- O'zbekcha TTS telefonda bo'lmasa, HTML ichidagi Google TTS zaxira usuli qoladi.
- Asl JARVIS interfeysi, Chat, TradingView, YouTube mini-player va API kalit oynasi saqlangan.
- Gemini, Groq va YouTube API kalitlari kodga yozilmaydi; ilova ichida kiritiladi.

APK YIG'ISH (kompyutersiz, telefonda GitHub orqali):
1. GitHub'da yangi PRIVATE repository yarating.
2. Ushbu ZIP'ni ochib, ichidagi fayl va papkalarni repository'ga yuklang (asosiy papka ichidagi fayllar root'da bo'lsin).
3. Actions bo'limini oching.
4. "Build JARVIS APK" workflow'ini tanlab, Run workflow bosing.
5. Build tugagach, JARVIS-APK artifact'ini yuklab oling; ichidagi app-debug.apk faylini telefonga o'rnating.

ESLATMA:
- Bu ZIP tayyor APK emas, APK yig'ish uchun Android Studio/Gradle loyihasi.
- Yangi ilova alohida Android package bo'lgani uchun avvalgi APK Builder ilovasidagi localStorage kalitlari avtomatik ko'chmasligi mumkin. Kalitlarni yangi ilovada bir marta qayta kiriting.
- Uzbek SpeechRecognizer mavjudligi telefondagi Google speech service va internetga bog'liq.
- Android TTS'da o'zbek ovozi bo'lmasa, mavjud zaxira Google TTS ishlatiladi.
