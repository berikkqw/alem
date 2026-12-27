# älem: мәдени және спорттық іс-шаралар афишасы

Kotlin, Jetpack Compose, Room, WorkManager. Android 8.0 (API 26) және одан жоғары.

## Команда

| Қатысушы | Модуль | Репозиторий |
|---|---|---|
| Қалдарбек Берік | Frontend | https://github.com/berikkqw/alem-frontend |
| Қайырбек Дарина | Деректер | https://github.com/kairbekva/alem-data |
| Қанатұлы Ернұр | Карта және құрылғы | https://github.com/eric2454/alem-device |
| Қанатұлы Қуат | Алгоритм және тест | https://github.com/DizzDer/alem-logic |

## APK жинау

1. `Afisha` папкасын `C:\Afisha` ішіне көшіріңіз. Жолда кирилл әріптері болса, Windows-та жинау кейде қате береді.
2. Android Studio: **File > Open**, `C:\Afisha` папкасын таңдаңыз. Нұсқасы Ladybug (2024.2.1) не одан жаңа болуы керек.
3. Gradle Sync біткенше күтіңіз. Бірінші рет интернет керек. Android SDK 35 сұраса, орнатуға келісіңіз.
   Android Gradle Plugin жаңартуды ұсынса, бас тартыңыз.
4. **Build > Build APK(s)** (жаңа нұсқаларда *Generate App Bundles or APKs > Generate APKs*).
5. Дайын файл: `app/build/outputs/apk/debug/app-debug.apk`.

"Incompatible Gradle JVM version" қатесі шықса: **Settings > Build Tools > Gradle > Gradle JDK** ішінен 21 (`jbr-21`) не 17 таңдап, қайта Sync жасаңыз. Java 25 бұл жобаға келмейді.

## Тапсырма талаптары қайда орындалған

| Талап | Файл |
|---|---|
| API/JSON жүктеу | `data/Repository.kt`, `data/EventJson.kt`, `assets/events.json` |
| Күн бойынша сүзу | `logic/Dates.kt`, `ui/AfishaScreen.kt` |
| Билет пен заметка Room-да | `data/Models.kt`, `data/AppDb.kt` |
| Бір күн бұрын еске салу | `remind/Reminders.kt` |

## Дизайн, карта, фото

- **Күндізгі және түнгі режим**: басты беттегі күн/ай белгісі немесе Баптау. Түстері `ui/Theme.kt` ішінде.
- **Сүзгі**: бір батырманың астында (`ui/FilterSheet.kt`). Күн, санат, қала. Қосылғандары бір жолда тұрады.
- **Карта**: `ui/MapScreen.kt`, `ui/GoogleMapView.kt`.
- **Фото**: Wikimedia Commons, ашық лицензия. Авторы іс-шара бетінде жазылады. Бірінші рет интернет керек, кейін дискіден ашылады.

### Google Maps кілті

Кілтсіз де жұмыс істейді: таңдалған орын кірістірілген Google картасында көрінеді.
Барлық орынның нүктесін бір картада көру үшін кілт керек:

1. console.cloud.google.com ішінде жоба ашып, төлем шотын (billing) қосыңыз, **Maps SDK for Android** қызметін іске қосыңыз.
2. **Credentials > Create credentials > API key**. Кілтті `kz.afisha.app` пакетімен шектеңіз.
3. Жобаның түбіндегі `local.properties` файлына жол қосыңыз: `MAPS_API_KEY=кілтіңіз`
4. Қайта Sync жасап, APK жинаңыз.

## Инновация

| Функция | Қалай жұмыс істейді | Файл |
|---|---|---|
| Ақылды ұсыныс | Билет, таңдаулы және заметкалардан талғам векторы жиналады, іс-шарамен косинус жақындығы есептеледі, себебі көрсетіледі | `logic/Recommender.kt` |
| Билет сканері | ZXing QR мен штрихкодты оқиды, код бастапқы пішімінде қайта салынады | `ui/DeviceInput.kt`, `ui/TicketsScreen.kt` |
| Уақыт қақтығысы | Қабаттасумен бірге жолға кететін уақыт ескеріледі: бір қалада 60 минут, қалалар арасында 6 сағат | `logic/Conflicts.kt` |
| Дауыспен іздеу | Танылған сөйлем күнге, санатқа, қалаға, бағаға бөлінеді. Қазақша және орысша | `logic/SmartQuery.kt` |

Дауысты мәтінге телефондағы Google қызметі айналдырады, оған интернет керек болуы мүмкін.
Қалған үш функция интернетсіз жұмыс істейді.

## Өз API-іңізді қосу

Баптау бетіне JSON қайтаратын `https://` сілтемені қойыңыз. Үлгісі: `api-example.json`.

- Міндетті өрістер: `id`, `title`, `start` (`2027-01-15T19:00`).
- `title`, `city`, `venue`, `about`: жай мәтін немесе `{"kk": "...", "ru": "..."}`.
- `category`: `CONCERT`, `THEATRE`, `EXHIBITION`, `FESTIVAL`, `FOOTBALL`, `HOCKEY`, `BASKETBALL`, `FIGHT`, `RUN`.
- Қосымша: `end` не `minutes`, `price` (теңге, 0 болса тегін), `tags`.
- Карта мен фото үшін: `lat`, `lng`, `image` (https), `imageCredit`, `imagePage`.

Ішкі тізімде өтетін жерлер нақты, ал іс-шаралардың өзі ойдан құрастырылған. Күндері ескірмеуі үшін бүгіннен бастап есептеледі.

## Тест

`app/src/test/.../LogicTest.kt`: 15 тест (іздеу, күн, еске салу, қақтығыс, ұсыныс, JSON).

Белгісі: Астанадағы Нұр Әлем шары. Логотип жазуы Outfit қарпінен. Oswald пен Outfit SIL Open Font License бойынша таратылады (`licenses/`).
