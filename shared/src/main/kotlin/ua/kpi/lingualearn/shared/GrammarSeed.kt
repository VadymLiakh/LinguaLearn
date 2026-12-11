package ua.kpi.lingualearn.shared

/**
 * Вбудований граматичний контент: теми з поясненням правила, прикладами,
 * реченнями для побудови і вправами на вибір правильної форми.
 *
 * Ідентифікатори детерміновані: тема = (номер курсу) * 100 + 50 + (номер теми),
 * тому вони не перетинаються з уроками лексики (101..106, 201..204, 301..303),
 * а результати вправ можна зберігати в тій самій таблиці results.
 */
object GrammarSeed {

    private class TopicSpec(
        val title: String,
        val level: String,
        val rule: String,
        val examples: List<GrammarExampleDto>,
        val sentences: List<SentenceSpec>,
        val gaps: List<GapSpec>,
    )

    private class SentenceSpec(val text: String, val translation: String, val distractors: List<String>, val alternatives: List<String>)
    private class GapSpec(val sentence: String, val translation: String, val options: List<String>)

    private fun ex(sentence: String, translation: String) = GrammarExampleDto(sentence, translation)

    private fun s(text: String, translation: String, distractors: List<String> = emptyList(), alternatives: List<String> = emptyList()) =
        SentenceSpec(text, translation, distractors, alternatives)

    /** Перший варіант — правильний; під час генерації вправи варіанти перемішуються. */
    private fun g(sentence: String, translation: String, correct: String, vararg wrong: String) =
        GapSpec(sentence, translation, listOf(correct) + wrong)

    private val english = listOf(
        TopicSpec(
            "Дієслово to be", "A1",
            """Дієслово to be («бути») у теперішньому часі має три форми:
• I am
• he / she / it is
• we / you / they are
На відміну від української, в англійському реченні to be не пропускають: «Я студент» — I am a student.
Заперечення: I am not, she is not (isn't), they are not (aren't).
Питання: дієслово стає перед підметом — Are you ready? Is he at home?""",
            listOf(
                ex("I am a student.", "Я студент."),
                ex("She is at home.", "Вона вдома."),
                ex("Are they your friends?", "Вони твої друзі?"),
            ),
            listOf(
                s("My brother is a doctor.", "Мій брат — лікар.", listOf("are")),
                s("We are from Ukraine.", "Ми з України.", listOf("is")),
                s("I am not tired.", "Я не втомився.", listOf("is")),
                s("Is your sister at school?", "Твоя сестра в школі?", listOf("Are")),
            ),
            listOf(
                g("I ___ happy today.", "Я сьогодні щасливий.", "am", "is", "are"),
                g("They ___ in Kyiv.", "Вони в Києві.", "are", "is", "am"),
                g("The coffee ___ hot.", "Кава гаряча.", "is", "are", "am"),
                g("___ you a teacher?", "Ви вчитель?", "Are", "Is", "Am"),
            ),
        ),
        TopicSpec(
            "Present Simple", "A1",
            """Present Simple описує звичні дії, факти і розклади.
• I / you / we / they work
• he / she / it works — до дієслова додаємо -s або -es (watches, goes)
Заперечення: don't / doesn't + дієслово без -s: She doesn't like coffee.
Питання: Do / Does + підмет + дієслово: Does he speak English?
Слова-маркери: always, usually, often, sometimes, every day.""",
            listOf(
                ex("I drink tea every morning.", "Я п'ю чай щоранку."),
                ex("She works in a hospital.", "Вона працює в лікарні."),
                ex("Does he speak English?", "Він розмовляє англійською?"),
            ),
            listOf(
                s("My father reads the news every day.", "Мій батько щодня читає новини.", listOf("read")),
                s("We usually walk to school.", "Ми зазвичай ходимо до школи пішки.", listOf("walks")),
                s("She doesn't like coffee.", "Вона не любить каву.", listOf("don't")),
                s("Do you play football?", "Ти граєш у футбол?", listOf("Does")),
            ),
            listOf(
                g("He ___ in a bank.", "Він працює в банку.", "works", "work", "working"),
                g("They ___ TV in the evening.", "Вони дивляться телевізор увечері.", "watch", "watches", "watching"),
                g("___ she live in Lviv?", "Вона живе у Львові?", "Does", "Do", "Is"),
                g("I ___ eat meat.", "Я не їм м'яса.", "don't", "doesn't", "not"),
            ),
        ),
        TopicSpec(
            "Артиклі a / an / the", "A1",
            """Неозначений артикль a / an вживаємо з обчислюваним іменником в однині, коли згадуємо предмет уперше або маємо на увазі «один із багатьох»: I have a cat.
an ставимо перед голосним звуком: an apple, an hour, an engineer.
Означений артикль the — коли зрозуміло, про який саме предмет ідеться, або він єдиний у своєму роді: the sun, the door of my room.""",
            listOf(
                ex("I have a cat.", "У мене є кіт."),
                ex("She eats an apple.", "Вона їсть яблуко."),
                ex("The cat is black.", "Цей кіт чорний."),
            ),
            listOf(
                s("There is a bank near the station.", "Біля вокзалу є банк.", listOf("an")),
                s("I need an umbrella.", "Мені потрібна парасолька.", listOf("a")),
                s("The museum opens at ten.", "Музей відкривається о десятій.", listOf("A")),
                s("She is an engineer.", "Вона інженерка.", listOf("a")),
            ),
            listOf(
                g("I see ___ elephant.", "Я бачу слона.", "an", "a", "the"),
                g("He is ___ good student.", "Він хороший студент.", "a", "an", "the"),
                g("___ sun is very bright today.", "Сонце сьогодні дуже яскраве.", "The", "A", "An"),
                g("Can you close ___ door, please?", "Можеш зачинити двері, будь ласка?", "the", "a", "an"),
            ),
        ),
        TopicSpec(
            "Present Continuous", "A2",
            """Present Continuous описує дію, яка відбувається зараз або тимчасово.
Будова: am / is / are + дієслово із закінченням -ing.
I am reading. She is cooking. They are playing.
Питання: Are you listening? What is he doing?
Слова-маркери: now, right now, at the moment, today, Look!""",
            listOf(
                ex("I am reading a book now.", "Я зараз читаю книжку."),
                ex("They are playing in the park.", "Вони грають у парку."),
                ex("What are you doing?", "Що ти робиш?"),
            ),
            listOf(
                s("She is cooking dinner now.", "Вона зараз готує вечерю.", listOf("cooks"), listOf("Now she is cooking dinner.")),
                s("We are waiting for the bus.", "Ми чекаємо на автобус.", listOf("wait")),
                s("It is raining at the moment.", "Зараз іде дощ.", listOf("rains"), listOf("At the moment it is raining.")),
                s("Are you listening to me?", "Ти мене слухаєш?", listOf("Do")),
            ),
            listOf(
                g("The children ___ in the garden now.", "Діти зараз бігають у саду.", "are running", "is running", "run"),
                g("I ___ a letter at the moment.", "Я зараз пишу листа.", "am writing", "write", "writing"),
                g("He ___ TV right now.", "Він зараз дивиться телевізор.", "is watching", "watches", "are watching"),
                g("What ___ you doing?", "Що ти робиш?", "are", "do", "is"),
            ),
        ),
        TopicSpec(
            "Past Simple", "A2",
            """Past Simple — завершена дія в минулому.
Правильні дієслова отримують закінчення -ed: work → worked, play → played.
Неправильні дієслова мають власну форму: go → went, see → saw, buy → bought.
Заперечення і питання утворюємо з did, а дієслово стоїть у початковій формі: I didn't go. Did you see it?
Слова-маркери: yesterday, last week, two days ago, in 2020.""",
            listOf(
                ex("I visited my grandmother yesterday.", "Учора я відвідав бабусю."),
                ex("We went to the sea last summer.", "Минулого літа ми їздили на море."),
                ex("Did you buy the tickets?", "Ти купив квитки?"),
            ),
            listOf(
                s("She bought a new phone last week.", "Минулого тижня вона купила новий телефон.", listOf("buys"),
                    listOf("Last week she bought a new phone.")),
                s("We watched a film yesterday.", "Учора ми дивилися фільм.", listOf("watch"),
                    listOf("Yesterday we watched a film.")),
                s("I didn't see him at the station.", "Я не бачив його на вокзалі.", listOf("saw")),
                s("Did they arrive on time?", "Вони прибули вчасно?", listOf("arrived")),
            ),
            listOf(
                g("I ___ to Lviv last month.", "Минулого місяця я їздив до Львова.", "went", "go", "goed"),
                g("She ___ the window an hour ago.", "Вона відчинила вікно годину тому.", "opened", "opens", "open"),
                g("We ___ go out yesterday.", "Учора ми нікуди не ходили.", "didn't", "don't", "weren't"),
                g("___ you call your mother?", "Ти подзвонив мамі?", "Did", "Do", "Were"),
            ),
        ),
        TopicSpec(
            "Present Perfect", "B1",
            """Present Perfect пов'язує минуле з теперішнім: важливий результат зараз або досвід «колись у житті».
Будова: have / has + третя форма дієслова (V3): I have finished, she has seen.
Слова-маркери: already, yet, just, ever, never, since, for.
Якщо названо точний час у минулому (yesterday, in 2020), потрібен Past Simple: We went to Paris in 2019.""",
            listOf(
                ex("I have already done my homework.", "Я вже зробив домашнє завдання."),
                ex("She has never been to London.", "Вона ніколи не була в Лондоні."),
                ex("Have you ever tried sushi?", "Ти колись куштував суші?"),
            ),
            listOf(
                s("We have lived here for five years.", "Ми живемо тут уже п'ять років.", listOf("has")),
                s("He has just finished his work.", "Він щойно закінчив роботу.", listOf("have")),
                s("I have never seen this film.", "Я ніколи не бачив цього фільму.", listOf("saw")),
                s("Have you found your keys yet?", "Ти вже знайшов свої ключі?", listOf("Did")),
            ),
            listOf(
                g("She ___ lost her passport.", "Вона загубила паспорт.", "has", "have", "is"),
                g("I have ___ this book twice.", "Я прочитав цю книжку двічі.", "read", "reading", "reads"),
                g("They ___ arrived yet.", "Вони ще не приїхали.", "haven't", "hasn't", "didn't"),
                g("We ___ to Paris in 2019.", "Ми їздили до Парижа у 2019 році.", "went", "have gone", "have been"),
            ),
        ),
    )

    private val german = listOf(
        TopicSpec(
            "Дієслово sein", "A1",
            """Дієслово sein («бути») неправильне, його форми треба запам'ятати:
• ich bin, du bist, er / sie / es ist
• wir sind, ihr seid, sie / Sie sind
У німецькому реченні дієслово-зв'язку не пропускають: «Я студент» — Ich bin Student.
Заперечення: Ich bin nicht müde. Питання: Bist du zu Hause?""",
            listOf(
                ex("Ich bin Student.", "Я студент."),
                ex("Das ist meine Mutter.", "Це моя мати."),
                ex("Wir sind müde.", "Ми втомилися."),
            ),
            listOf(
                s("Mein Bruder ist Arzt.", "Мій брат — лікар.", listOf("sind")),
                s("Wir sind aus der Ukraine.", "Ми з України.", listOf("ist")),
                s("Bist du zu Hause?", "Ти вдома?", listOf("Ist")),
                s("Das Wasser ist kalt.", "Вода холодна.", listOf("bin")),
            ),
            listOf(
                g("Ich ___ müde.", "Я втомився.", "bin", "ist", "bist"),
                g("Du ___ mein Freund.", "Ти мій друг.", "bist", "bin", "seid"),
                g("Anna ___ Lehrerin.", "Анна — вчителька.", "ist", "sind", "bin"),
                g("Ihr ___ sehr nett.", "Ви дуже милі.", "seid", "sind", "ist"),
            ),
        ),
        TopicSpec(
            "Порядок слів у реченні", "A1",
            """У німецькому розповідному реченні дієслово завжди стоїть на другому місці.
Якщо речення починається не з підмета, а, наприклад, зі слова часу чи місця, підмет переходить одразу після дієслова:
Ich lerne heute Deutsch. → Heute lerne ich Deutsch.
У питанні без питального слова дієслово стоїть першим: Lernst du Deutsch?
З питальним словом — другим: Wo wohnst du?""",
            listOf(
                ex("Ich trinke morgens Kaffee.", "Я п'ю каву вранці."),
                ex("Morgen fahren wir nach Berlin.", "Завтра ми їдемо до Берліна."),
                ex("Wohnst du in Kiew?", "Ти живеш у Києві?"),
            ),
            listOf(
                s("Heute kocht mein Vater.", "Сьогодні готує мій батько.", listOf("kochen"), listOf("Mein Vater kocht heute.")),
                s("Am Abend lese ich ein Buch.", "Увечері я читаю книжку.", listOf("lesen"), listOf("Ich lese am Abend ein Buch.")),
                s("Spielst du gern Fußball?", "Ти любиш грати у футбол?", listOf("spielen")),
                s("Morgen fahren wir nach Berlin.", "Завтра ми їдемо до Берліна.", listOf("fährt"), listOf("Wir fahren morgen nach Berlin.")),
            ),
            listOf(
                g("Heute ___ ich ins Kino.", "Сьогодні я йду в кіно.", "gehe", "geht", "gehen"),
                g("Am Montag ___ wir Deutsch.", "У понеділок ми вчимо німецьку.", "lernen", "lernt", "lerne"),
                g("Wo ___ du?", "Де ти живеш?", "wohnst", "wohnt", "wohne"),
                g("Jetzt ___ er Musik.", "Зараз він слухає музику.", "hört", "höre", "hören"),
            ),
        ),
        TopicSpec(
            "Артиклі der / die / das", "A1",
            """Кожен німецький іменник має граматичний рід, який показує артикль:
• der — чоловічий рід (der Vater, der Tisch)
• die — жіночий рід (die Mutter, die Stadt)
• das — середній рід (das Kind, das Buch)
У множині для всіх родів — die. Неозначені артиклі: ein (чоловічий і середній рід), eine (жіночий рід).
Рід німецького слова часто не збігається з українським, тому іменник варто вчити разом з артиклем.""",
            listOf(
                ex("Der Tisch ist groß.", "Стіл великий."),
                ex("Die Stadt ist schön.", "Місто гарне."),
                ex("Das Kind spielt.", "Дитина грається."),
            ),
            listOf(
                s("Die Frau trinkt Tee.", "Жінка п'є чай.", listOf("Der")),
                s("Das Brot ist frisch.", "Хліб свіжий.", listOf("Die")),
                s("Der Bahnhof ist dort.", "Вокзал там.", listOf("Das")),
                s("Ich habe eine Schwester.", "У мене є сестра.", listOf("ein")),
            ),
            listOf(
                g("___ Mann liest.", "Чоловік читає.", "Der", "Die", "Das"),
                g("___ Buch ist interessant.", "Книжка цікава.", "Das", "Der", "Die"),
                g("___ Lampe ist neu.", "Лампа нова.", "Die", "Der", "Das"),
                g("Das ist ___ Katze.", "Це кішка.", "eine", "ein", "der"),
            ),
        ),
        TopicSpec(
            "Модальні дієслова", "A2",
            """Модальні дієслова können (могти, вміти), müssen (мусити), wollen (хотіти), dürfen (мати дозвіл) відмінюються неправильно:
• ich kann, du kannst, er / sie kann, wir können
• ich muss, du musst, er / sie muss, wir müssen
• ich will, du willst, er / sie will, wir wollen
Модальне дієслово стоїть на другому місці, а основне дієслово в інфінітиві переходить у кінець речення (рамкова конструкція): Ich kann gut schwimmen.""",
            listOf(
                ex("Ich kann gut schwimmen.", "Я добре вмію плавати."),
                ex("Du musst heute arbeiten.", "Ти мусиш сьогодні працювати."),
                ex("Wir wollen ins Kino gehen.", "Ми хочемо піти в кіно."),
            ),
            listOf(
                s("Er kann sehr gut kochen.", "Він дуже добре вміє готувати.", listOf("kocht")),
                s("Ich muss morgen früh aufstehen.", "Завтра я мушу рано вставати.", listOf("stehe"),
                    listOf("Morgen muss ich früh aufstehen.")),
                s("Willst du Tee trinken?", "Хочеш випити чаю?", listOf("trinkst")),
                s("Wir können hier parken.", "Ми можемо тут паркуватися.", listOf("könnt"), listOf("Hier können wir parken.")),
            ),
            listOf(
                g("Ich ___ Deutsch sprechen.", "Я вмію розмовляти німецькою.", "kann", "kannst", "können"),
                g("Du ___ mehr schlafen.", "Тобі треба більше спати.", "musst", "muss", "müssen"),
                g("Er ___ Arzt werden.", "Він хоче стати лікарем.", "will", "willst", "wollen"),
                g("Wir ___ jetzt gehen.", "Нам треба вже йти.", "müssen", "muss", "musst"),
            ),
        ),
        TopicSpec(
            "Минулий час Perfekt", "A2",
            """Perfekt — минулий час, який найчастіше вживають у розмові.
Будова: haben або sein + Partizip II у кінці речення.
Partizip II правильних дієслів: ge- + основа + -t (machen → gemacht, kaufen → gekauft).
Неправильні дієслова мають форму на -en (sehen → gesehen, trinken → getrunken).
Більшість дієслів утворює Perfekt з haben, а дієслова руху і зміни стану — з sein: Ich bin nach Berlin gefahren.""",
            listOf(
                ex("Ich habe einen Film gesehen.", "Я подивився фільм."),
                ex("Wir sind nach Wien gefahren.", "Ми поїхали до Відня."),
                ex("Hast du schon gegessen?", "Ти вже поїв?"),
            ),
            listOf(
                s("Ich habe ein Buch gekauft.", "Я купив книжку.", listOf("bin")),
                s("Sie ist nach Hause gegangen.", "Вона пішла додому.", listOf("hat")),
                s("Wir haben Kaffee getrunken.", "Ми пили каву.", listOf("trinken")),
                s("Hast du die Hausaufgaben gemacht?", "Ти зробив домашнє завдання?", listOf("Bist")),
            ),
            listOf(
                g("Ich ___ gestern Fußball gespielt.", "Учора я грав у футбол.", "habe", "bin", "hat"),
                g("Er ___ nach München gefahren.", "Він поїхав до Мюнхена.", "ist", "hat", "habe"),
                g("Wir haben Pizza ___.", "Ми їли піцу.", "gegessen", "essen", "gegesst"),
                g("Habt ihr den Film ___?", "Ви подивилися фільм?", "gesehen", "gesieht", "sehen"),
            ),
        ),
        TopicSpec(
            "Підрядні речення: weil і dass", "B1",
            """Сполучники weil (бо, тому що) і dass (що) починають підрядне речення. Перед ними завжди ставиться кома.
У підрядному реченні відмінюване дієслово стоїть у самому кінці:
• Ich lerne Deutsch, weil ich in Berlin arbeite.
• Ich weiß, dass du müde bist.
Якщо є модальне дієслово або Perfekt, у кінці стоїть саме відмінювана форма: …, weil ich arbeiten muss. …, dass er gekommen ist.""",
            listOf(
                ex("Ich bleibe zu Hause, weil ich krank bin.", "Я залишаюся вдома, бо я хворий."),
                ex("Ich glaube, dass er recht hat.", "Я думаю, що він має рацію."),
                ex("Sie sagt, dass sie morgen kommt.", "Вона каже, що прийде завтра."),
            ),
            listOf(
                s("Ich komme nicht, weil ich arbeiten muss.", "Я не прийду, бо мушу працювати.", listOf("denn")),
                s("Er sagt, dass er keine Zeit hat.", "Він каже, що не має часу.", listOf("hatte")),
                s("Ich hoffe, dass du kommst.", "Я сподіваюся, що ти прийдеш.", listOf("kommt")),
                s("Wir lernen viel, weil die Prüfung schwer ist.", "Ми багато вчимося, бо іспит складний.", listOf("sind")),
            ),
            listOf(
                g("Ich trinke Kaffee, weil ich müde ___.", "Я п'ю каву, бо я втомився.", "bin", "ist", "sein"),
                g("Ich weiß, ___ er in Wien wohnt.", "Я знаю, що він живе у Відні.", "dass", "weil", "denn"),
                g("Sie lernt Deutsch, weil sie in Deutschland ___ will.", "Вона вчить німецьку, бо хоче працювати в Німеччині.", "arbeiten", "arbeitet", "gearbeitet"),
                g("Er sagt, dass er gestern im Kino ___.", "Він каже, що вчора був у кіно.", "war", "ist", "sein"),
            ),
        ),
    )

    private val spanish = listOf(
        TopicSpec(
            "Ser і estar", "A1",
            """В іспанській мові є два дієслова «бути»:
• ser — постійні ознаки: походження, професія, характер (Soy de Ucrania. Ella es médica.)
• estar — тимчасовий стан і місцезнаходження (Estoy cansado. El libro está en la mesa.)
Форми ser: soy, eres, es, somos, sois, son.
Форми estar: estoy, estás, está, estamos, estáis, están.""",
            listOf(
                ex("Soy estudiante.", "Я студент."),
                ex("Madrid es una ciudad grande.", "Мадрид — велике місто."),
                ex("Estamos en casa.", "Ми вдома."),
            ),
            listOf(
                s("Mi hermano es alto.", "Мій брат високий.", listOf("está")),
                s("La sopa está caliente.", "Суп гарячий.", listOf("es")),
                s("Somos de Ucrania.", "Ми з України.", listOf("Estamos")),
                s("¿Dónde está la estación?", "Де вокзал?", listOf("es")),
            ),
            listOf(
                g("Yo ___ ucraniano.", "Я українець.", "soy", "estoy", "es"),
                g("Ella ___ en el parque.", "Вона в парку.", "está", "es", "son"),
                g("Nosotros ___ cansados.", "Ми втомлені.", "estamos", "somos", "están"),
                g("Ellos ___ médicos.", "Вони лікарі.", "son", "están", "es"),
            ),
        ),
        TopicSpec(
            "Дієслова на -ar", "A1",
            """Правильні дієслова на -ar (hablar, trabajar, estudiar) відмінюються так: відкидаємо -ar і додаємо закінчення особи:
• yo hablo, tú hablas, él / ella habla
• nosotros hablamos, vosotros habláis, ellos hablan
Займенник-підмет часто пропускають, бо особу вже показує закінчення: Hablo español.
Заперечення — no перед дієсловом: No trabajo hoy.""",
            listOf(
                ex("Hablo español.", "Я розмовляю іспанською."),
                ex("Ella trabaja en un banco.", "Вона працює в банку."),
                ex("¿Estudias inglés?", "Ти вивчаєш англійську?"),
            ),
            listOf(
                s("Mi madre trabaja en un hospital.", "Моя мати працює в лікарні.", listOf("trabajo")),
                s("Nosotros estudiamos en la biblioteca.", "Ми навчаємося в бібліотеці.", listOf("estudian")),
                s("¿Hablas inglés?", "Ти розмовляєш англійською?", listOf("Hablo")),
                s("Ellos compran pan.", "Вони купують хліб.", listOf("compra")),
            ),
            listOf(
                g("Yo ___ en Kyiv.", "Я працюю в Києві.", "trabajo", "trabaja", "trabajas"),
                g("Tú ___ muy bien.", "Ти дуже добре співаєш.", "cantas", "canto", "cantan"),
                g("Ella ___ té.", "Вона купує чай.", "compra", "compro", "compramos"),
                g("Nosotros ___ español.", "Ми розмовляємо іспанською.", "hablamos", "hablan", "habla"),
            ),
        ),
        TopicSpec(
            "Артиклі el / la / los / las", "A1",
            """Іспанські іменники бувають чоловічого і жіночого роду, і артикль узгоджується з ними:
• el — чоловічий рід, однина (el libro); los — множина (los libros)
• la — жіночий рід, однина (la casa); las — множина (las casas)
Зазвичай слова на -o — чоловічого роду, на -a — жіночого, але є винятки: el día, la mano.
Неозначені артиклі: un, una, unos, unas.""",
            listOf(
                ex("El pan está fresco.", "Хліб свіжий."),
                ex("La manzana es verde.", "Яблуко зелене."),
                ex("Los niños juegan.", "Діти граються."),
            ),
            listOf(
                s("La casa es grande.", "Будинок великий.", listOf("El")),
                s("Los libros están en la mesa.", "Книжки на столі.", listOf("Las")),
                s("Tengo una hermana.", "У мене є сестра.", listOf("un")),
                s("El queso es de Francia.", "Сир з Франції.", listOf("La")),
            ),
            listOf(
                g("___ perro es negro.", "Собака чорний.", "El", "La", "Los"),
                g("___ chicas cantan.", "Дівчата співають.", "Las", "Los", "La"),
                g("Quiero ___ manzana.", "Я хочу яблуко.", "una", "un", "unos"),
                g("___ días son largos.", "Дні довгі.", "Los", "Las", "El"),
            ),
        ),
        TopicSpec(
            "Майбутнє: ir a + інфінітив", "A2",
            """Щоб сказати про плани на найближче майбутнє, в іспанській використовують конструкцію ir a + інфінітив («збиратися щось зробити»).
Форми дієслова ir: voy, vas, va, vamos, vais, van.
Voy a estudiar. — Я збираюся вчитися. ¿Vas a venir? — Ти прийдеш?
Слова-маркери: mañana, esta noche, el próximo año.""",
            listOf(
                ex("Voy a estudiar esta noche.", "Сьогодні ввечері я буду вчитися."),
                ex("Mañana vamos a visitar a mis abuelos.", "Завтра ми відвідаємо бабусю й дідуся."),
                ex("¿Qué vas a hacer?", "Що ти збираєшся робити?"),
            ),
            listOf(
                s("Voy a comprar pan.", "Я збираюся купити хліб.", listOf("Va")),
                s("Ellos van a viajar a México.", "Вони збираються поїхати до Мексики.", listOf("vamos")),
                s("¿Vas a venir mañana?", "Ти прийдеш завтра?", listOf("Voy")),
                s("Nosotros vamos a cocinar la cena.", "Ми збираємося приготувати вечерю.", listOf("van")),
            ),
            listOf(
                g("Yo ___ a leer un libro.", "Я збираюся почитати книжку.", "voy", "va", "vas"),
                g("Ella ___ a trabajar mañana.", "Вона працюватиме завтра.", "va", "van", "voy"),
                g("Nosotros ___ a ver una película.", "Ми збираємося подивитися фільм.", "vamos", "van", "vais"),
                g("¿Tú ___ a estudiar hoy?", "Ти сьогодні вчитимешся?", "vas", "va", "vamos"),
            ),
        ),
        TopicSpec(
            "Дієслово gustar", "A2",
            """Дієслово gustar («подобатися») будується так само, як українське «мені подобається»: того, кому подобається, позначає займенник me, te, le, nos, os, les.
Якщо подобається одна річ або дія — gusta: Me gusta el café. Me gusta bailar.
Якщо подобаються кілька речей — gustan: Me gustan las manzanas.
Заперечення: No me gusta el té.""",
            listOf(
                ex("Me gusta la música.", "Мені подобається музика."),
                ex("¿Te gustan los gatos?", "Тобі подобаються коти?"),
                ex("A ella no le gusta el queso.", "Їй не подобається сир."),
            ),
            listOf(
                s("Me gusta mucho el chocolate.", "Мені дуже подобається шоколад.", listOf("gustan")),
                s("Nos gustan las películas.", "Нам подобаються фільми.", listOf("gusta")),
                s("¿Te gusta bailar?", "Тобі подобається танцювати?", listOf("gustan")),
                s("No me gusta el café.", "Мені не подобається кава.", listOf("te")),
            ),
            listOf(
                g("Me ___ los libros.", "Мені подобаються книжки.", "gustan", "gusta", "gusto"),
                g("¿Te ___ el té?", "Тобі подобається чай?", "gusta", "gustan", "gustas"),
                g("A mi hermano ___ gusta el fútbol.", "Моєму братові подобається футбол.", "le", "me", "les"),
                g("___ gusta viajar.", "Нам подобається подорожувати.", "Nos", "Les", "Me"),
            ),
        ),
        TopicSpec(
            "Pretérito perfecto: he hablado", "B1",
            """Pretérito perfecto описує дії, які сталися в період, що ще триває (hoy, esta semana, este año), і досвід (nunca, ya, todavía no).
Будова: haber + participio.
• Форми haber: he, has, ha, hemos, habéis, han.
• Participio: -ar → -ado (hablar → hablado), -er / -ir → -ido (comer → comido, vivir → vivido).
Неправильні: hacer → hecho, ver → visto, decir → dicho, escribir → escrito, volver → vuelto.""",
            listOf(
                ex("Hoy he trabajado mucho.", "Сьогодні я багато працював."),
                ex("¿Has estado en España?", "Ти бував в Іспанії?"),
                ex("Todavía no hemos comido.", "Ми ще не їли."),
            ),
            listOf(
                s("Esta semana he leído un libro.", "Цього тижня я прочитав книжку.", listOf("leí"),
                    listOf("He leído un libro esta semana.")),
                s("¿Has visto esta película?", "Ти бачив цей фільм?", listOf("ha")),
                s("Nunca hemos estado en México.", "Ми ніколи не були в Мексиці.", listOf("han")),
                s("Mis padres han vuelto a casa.", "Мої батьки повернулися додому.", listOf("volvido")),
            ),
            listOf(
                g("Hoy ___ comido paella.", "Сьогодні я їв паелью.", "he", "ha", "has"),
                g("¿Qué has ___ este fin de semana?", "Що ти робив на цих вихідних?", "hecho", "hacido", "hace"),
                g("Ellos ___ viajado mucho este año.", "Цього року вони багато подорожували.", "han", "ha", "hemos"),
                g("Todavía no he ___ la carta.", "Я ще не написав листа.", "escrito", "escribido", "escribo"),
            ),
        ),
    )

    private val byCourse = listOf("en" to english, "de" to german, "es" to spanish)

    val topics: List<GrammarTopicDto> = byCourse.flatMapIndexed { ci, (code, specs) ->
        specs.mapIndexed { ti, t ->
            val topicId = (ci + 1) * 100L + 50 + (ti + 1)
            GrammarTopicDto(
                id = topicId,
                courseCode = code,
                orderIndex = ti + 1,
                title = t.title,
                level = t.level,
                rule = t.rule,
                examples = t.examples,
                sentences = t.sentences.mapIndexed { i, s ->
                    SentenceDto(topicId * 100 + (i + 1), s.text, s.translation, s.distractors, s.alternatives)
                },
                gaps = t.gaps.mapIndexed { i, gap ->
                    GapDto(topicId * 100 + 50 + (i + 1), gap.sentence, gap.translation, gap.options, correctIndex = 0)
                },
            )
        }
    }

    fun topicsFor(courseCode: String): List<GrammarTopicDto> = topics.filter { it.courseCode == courseCode }

    /** Курс, до якого належить урок або граматична тема (для синхронізації результатів). */
    fun courseOf(id: Long): String? =
        topics.firstOrNull { it.id == id }?.courseCode ?: SeedData.lessons.firstOrNull { it.id == id }?.courseCode
}
