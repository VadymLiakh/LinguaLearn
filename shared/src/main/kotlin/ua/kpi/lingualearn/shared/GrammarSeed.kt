package ua.kpi.lingualearn.shared

/**
 * Вбудований граматичний контент: теми з поясненням правила, прикладами,
 * реченнями для побудови і вправами на вибір правильної форми.
 *
 * Ідентифікатори детерміновані: тема = (номер курсу) * 100 + 50 + (номер теми),
 * тому вони не перетинаються з уроками лексики (101..112, 201..212, 301..312),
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
                s("She is cooking dinner now.", "Вона зараз готує вечерю.", listOf("cook"), listOf("Now she is cooking dinner.")),
                s("We are waiting for the bus.", "Ми чекаємо на автобус.", listOf("waits")),
                s("It is raining at the moment.", "Зараз іде дощ.", listOf("rain"), listOf("At the moment it is raining.")),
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
                s("I have never seen this film.", "Я ніколи не бачив цього фільму.", listOf("sees")),
                s("Have you found your keys yet?", "Ти вже знайшов свої ключі?", listOf("Did")),
            ),
            listOf(
                g("She ___ lost her passport.", "Вона загубила паспорт.", "has", "have", "is"),
                g("I have ___ this book twice.", "Я прочитав цю книжку двічі.", "read", "reading", "reads"),
                g("They ___ arrived yet.", "Вони ще не приїхали.", "haven't", "hasn't", "didn't"),
                g("We ___ to Paris in 2019.", "Ми їздили до Парижа у 2019 році.", "went", "have gone", "have been"),
            ),
        ),
        TopicSpec(
            "There is / there are", "A1",
            """Конструкція there is / there are означає «є, знаходиться» і повідомляє, що десь щось є.
• there is — з одниною і незлічуваними іменниками: There is a park near my house.
• there are — з множиною: There are two cafés in this street.
Заперечення: there isn't / there aren't. Питання: Is there…? Are there…?
Українською такі речення часто починаються з місця: «На столі є книжка» — There is a book on the table.""",
            listOf(
                ex("There is a cat in the garden.", "У саду є кіт."),
                ex("There are five rooms in the house.", "У будинку п'ять кімнат."),
                ex("Is there a bank near here?", "Тут поблизу є банк?"),
            ),
            listOf(
                s("There is a book on the table.", "На столі є книжка.", listOf("are")),
                s("There are two beds in the room.", "У кімнаті два ліжка.", listOf("is")),
                s("Is there a pharmacy here?", "Тут є аптека?", listOf("Are")),
                s("There aren't any chairs in the kitchen.", "На кухні немає стільців.", listOf("isn't")),
            ),
            listOf(
                g("There ___ a window in my room.", "У моїй кімнаті є вікно.", "is", "are", "be"),
                g("There ___ three apples on the table.", "На столі три яблука.", "are", "is", "am"),
                g("___ there a shop near your house?", "Біля твого будинку є магазин?", "Is", "Are", "Do"),
                g("There ___ any milk in the fridge.", "У холодильнику немає молока.", "isn't", "aren't", "don't"),
            ),
        ),
        TopicSpec(
            "Присвійні займенники my, your, his", "A1",
            """Присвійні займенники показують, кому щось належить, і стоять перед іменником:
I → my, you → your, he → his, she → her, it → its, we → our, they → their.
В англійській немає слова «свій»: «Він любить свою сестру» — He loves his sister. «Вони продали свою машину» — They sold their car.
Не плутайте its (його, її — про предмет чи тварину) та it's (= it is).""",
            listOf(
                ex("This is my brother.", "Це мій брат."),
                ex("Her name is Olena.", "Її звуть Олена."),
                ex("They love their dog.", "Вони люблять свого собаку."),
            ),
            listOf(
                s("Our house is near the park.", "Наш будинок біля парку.", listOf("We")),
                s("He lives with his parents.", "Він живе зі своїми батьками.", listOf("him")),
                s("What is your name?", "Як тебе звати?", listOf("you")),
                s("Their kitchen is very big.", "Їхня кухня дуже велика.", listOf("They")),
            ),
            listOf(
                g("She is reading ___ book.", "Вона читає свою книжку.", "her", "his", "she"),
                g("We often visit ___ grandmother.", "Ми часто відвідуємо нашу бабусю.", "our", "we", "us"),
                g("Tom and Anna sold ___ car.", "Том і Анна продали свою машину.", "their", "they", "there"),
                g("The dog is eating ___ food.", "Собака їсть свою їжу.", "its", "it's", "it"),
            ),
        ),
        TopicSpec(
            "Ступені порівняння прикметників", "A2",
            """Ступені порівняння прикметників:
• короткі (один склад): -er / -est — cheap → cheaper → the cheapest; big → bigger → the biggest.
• на -y: easy → easier → the easiest.
• довгі (два склади і більше): more / the most — expensive → more expensive → the most expensive.
• неправильні: good → better → the best; bad → worse → the worst.
Порівнюючи два предмети, вживаємо than: My brother is taller than me.""",
            listOf(
                ex("This bag is cheaper than that one.", "Ця сумка дешевша за ту."),
                ex("It's the most expensive hotel in the city.", "Це найдорожчий готель у місті."),
                ex("Today is better than yesterday.", "Сьогодні краще, ніж учора."),
            ),
            listOf(
                s("My sister is older than me.", "Моя сестра старша за мене.", listOf("more")),
                s("This is the best restaurant in town.", "Це найкращий ресторан у місті.", listOf("most")),
                s("The train is faster than the bus.", "Потяг швидший за автобус.", listOf("fast")),
                s("English is easier than German.", "Англійська легша за німецьку.", listOf("more")),
            ),
            listOf(
                g("Kyiv is ___ than Lviv.", "Київ більший за Львів.", "bigger", "biger", "more big"),
                g("This dress is ___ than that one.", "Ця сукня дорожча за ту.", "more expensive", "expensiver", "most expensive"),
                g("It is the ___ day of the year.", "Це найспекотніший день року.", "hottest", "hotest", "most hot"),
                g("My English is ___ than last year.", "Моя англійська краща, ніж торік.", "better", "gooder", "best"),
            ),
        ),
        TopicSpec(
            "Майбутнє: will і going to", "A2",
            """Для майбутнього часу в англійській є дві основні форми:
• going to + дієслово — заздалегідь заплановані наміри і те, що вже видно зараз: I'm going to visit my aunt on Sunday. Look at the clouds! It's going to rain.
• will + дієслово — рішення, прийняте в момент мовлення, обіцянка, прогноз-думка: I'll help you. I think she will win.
Заперечення: won't (= will not), I'm not going to… Питання: Will you…? Are you going to…?""",
            listOf(
                ex("We are going to buy a new car.", "Ми збираємося купити нову машину."),
                ex("I'll call you tomorrow.", "Я подзвоню тобі завтра."),
                ex("I think it will be sunny.", "Думаю, буде сонячно."),
            ),
            listOf(
                s("I am going to study tonight.", "Сьогодні ввечері я збираюся вчитися.", listOf("studies")),
                s("She will help you.", "Вона тобі допоможе.", listOf("helping")),
                s("They are going to travel to Spain.", "Вони збираються поїхати до Іспанії.", listOf("is")),
                s("Will you open the window?", "Ти відчиниш вікно?", listOf("Are")),
            ),
            listOf(
                g("Look at the sky! It's ___ to rain.", "Подивись на небо! Зараз піде дощ.", "going", "will", "go"),
                g("Don't worry, I ___ help you.", "Не хвилюйся, я тобі допоможу.", "will", "am", "going"),
                g("We ___ going to visit our grandparents.", "Ми збираємося відвідати бабусю і дідуся.", "are", "will", "is"),
                g("I think she ___ pass the exam.", "Думаю, вона складе іспит.", "will", "is", "going"),
            ),
        ),
        TopicSpec(
            "Модальні must, have to, should", "B1",
            """Модальні дієслова виражають обов'язок і пораду. Після must і should дієслово стоїть без to:
• must — обов'язок, який відчуває сам мовець, або правило: I must finish this today. You must wear a seatbelt.
• have to — обов'язок через зовнішні обставини: I have to get up at six for work. У третій особі однини: she has to.
• should — порада: You should see a doctor.
Заперечення різні за змістом: mustn't — заборонено; don't have to — не обов'язково; shouldn't — не варто.""",
            listOf(
                ex("You must stop at a red light.", "На червоне світло треба зупинитися."),
                ex("She has to work on Saturdays.", "Їй доводиться працювати по суботах."),
                ex("You should drink more water.", "Тобі варто пити більше води."),
            ),
            listOf(
                s("You should go to bed early.", "Тобі варто лягати спати рано.", listOf("going")),
                s("We have to wear a uniform.", "Ми мусимо носити форму.", listOf("has")),
                s("You mustn't smoke here.", "Тут не можна курити.", listOf("not")),
                s("He doesn't have to come tomorrow.", "Йому не обов'язково приходити завтра.", listOf("don't")),
            ),
            listOf(
                g("You look tired. You ___ rest.", "Ти виглядаєш утомленим. Тобі варто відпочити.", "should", "have", "mustn't"),
                g("She ___ to get up at six every day.", "Їй доводиться вставати о шостій щодня.", "has", "have", "must"),
                g("You ___ use your phone during the exam.", "Під час іспиту не можна користуватися телефоном.", "mustn't", "don't have to", "shouldn't to"),
                g("It's Sunday, so I ___ go to work.", "Сьогодні неділя, тож мені не треба йти на роботу.", "don't have to", "mustn't", "doesn't have to"),
            ),
        ),
        TopicSpec(
            "Умовні речення: if + Present Simple", "B1",
            """Умовні речення першого типу описують реальну ситуацію в майбутньому та її наслідок:
If + Present Simple, … will + дієслово.
If it rains, we will stay at home. — Якщо піде дощ, ми залишимося вдома.
Зверніть увагу: у частині з if вживаємо теперішній час, хоча українською там майбутній («якщо піде»).
Частини можна поміняти місцями, тоді кома не потрібна: We will stay at home if it rains.
Замість if можна вжити when (коли) або unless (якщо не).""",
            listOf(
                ex("If you study, you will pass the exam.", "Якщо будеш учитися, складеш іспит."),
                ex("I'll call you if I have time.", "Я подзвоню тобі, якщо матиму час."),
                ex("If we recycle, there will be less rubbish.", "Якщо ми будемо переробляти відходи, сміття стане менше."),
            ),
            listOf(
                s("If it rains, we will stay at home.", "Якщо піде дощ, ми залишимося вдома.", listOf("rain"),
                    listOf("We will stay at home if it rains.")),
                s("She will be angry if you are late.", "Вона розсердиться, якщо ти запізнишся.", listOf("would"),
                    listOf("If you are late, she will be angry.")),
                s("If I have time, I will help you.", "Якщо матиму час, я тобі допоможу.", listOf("had"),
                    listOf("I will help you if I have time.")),
                s("What will you do if you miss the train?", "Що ти робитимеш, якщо запізнишся на потяг?", listOf("missed")),
            ),
            listOf(
                g("If you ___ hard, you will succeed.", "Якщо наполегливо працюватимеш, досягнеш успіху.", "work", "will work", "worked"),
                g("If it is sunny, we ___ go to the beach.", "Якщо буде сонячно, ми підемо на пляж.", "will", "would", "are"),
                g("I won't go out if it ___ cold.", "Я не вийду надвір, якщо буде холодно.", "is", "will be", "be"),
                g("We will miss the bus ___ we hurry.", "Ми спізнимося на автобус, якщо не поквапимося.", "unless", "if", "when"),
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
                s("Er kann sehr gut kochen.", "Він дуже добре вміє готувати.", listOf("kochst")),
                s("Ich muss morgen früh aufstehen.", "Завтра я мушу рано вставати.", listOf("stehe"),
                    listOf("Morgen muss ich früh aufstehen.")),
                s("Willst du Tee trinken?", "Хочеш випити чаю?", listOf("trinkt")),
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
                s("Ich komme nicht, weil ich arbeiten muss.", "Я не прийду, бо мушу працювати.", listOf("dass")),
                s("Er sagt, dass er keine Zeit hat.", "Він каже, що не має часу.", listOf("haben")),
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
        TopicSpec(
            "Теперішній час: відмінювання дієслів", "A1",
            """Більшість німецьких дієслів у теперішньому часі відмінюються за зразком: від інфінітива відкидаємо -en і додаємо закінчення.
machen: ich mache, du machst, er / sie / es macht, wir machen, ihr macht, sie / Sie machen.
Якщо основа закінчується на -t або -d, додаємо -e-: du arbeitest, er arbeitet.
У деяких сильних дієсловах у формах du і er / sie / es змінюється голосна: fahren → du fährst, er fährt; sprechen → du sprichst, er spricht.""",
            listOf(
                ex("Ich wohne in Kiew.", "Я живу в Києві."),
                ex("Du arbeitest viel.", "Ти багато працюєш."),
                ex("Er spricht gut Deutsch.", "Він добре розмовляє німецькою."),
            ),
            listOf(
                s("Wir kochen heute zusammen.", "Сьогодні ми готуємо разом.", listOf("kocht"),
                    listOf("Heute kochen wir zusammen.")),
                s("Was machst du am Wochenende?", "Що ти робиш на вихідних?", listOf("macht")),
                s("Sie fährt mit dem Bus.", "Вона їде автобусом.", listOf("fahrt")),
                s("Ihr lernt sehr schnell.", "Ви дуже швидко вчитеся.", listOf("lernen")),
            ),
            listOf(
                g("Ich ___ gern Musik.", "Я люблю слухати музику.", "höre", "hört", "hören"),
                g("Du ___ in einer Bank.", "Ти працюєш у банку.", "arbeitest", "arbeitst", "arbeitet"),
                g("Er ___ nach Hause.", "Він їде додому.", "fährt", "fahrt", "fahre"),
                g("Wir ___ Deutsch.", "Ми вчимо німецьку.", "lernen", "lernt", "lerne"),
            ),
        ),
        TopicSpec(
            "Заперечення: nicht і kein", "A1",
            """У німецькій є два способи заперечення:
• kein — заперечує іменник з неозначеним артиклем або без артикля і відмінюється як ein: kein Auto, keine Zeit, keine Kinder.
Ich habe ein Auto. → Ich habe kein Auto.
• nicht — заперечує дієслово, прикметник, прислівник або іменник з означеним артиклем: Ich schlafe nicht. Das ist nicht teuer.
Nicht зазвичай стоїть у кінці речення або перед словом, яке заперечує.""",
            listOf(
                ex("Ich habe keine Zeit.", "У мене немає часу."),
                ex("Das Zimmer ist nicht groß.", "Кімната невелика."),
                ex("Wir haben keinen Fernseher.", "У нас немає телевізора."),
            ),
            listOf(
                s("Ich trinke keinen Kaffee.", "Я не п'ю каву.", listOf("nicht")),
                s("Er kommt heute nicht.", "Він сьогодні не прийде.", listOf("kein")),
                s("Das ist keine Küche.", "Це не кухня.", listOf("nicht")),
                s("Die Wohnung ist nicht teuer.", "Квартира недорога.", listOf("keine")),
            ),
            listOf(
                g("Ich habe ___ Bruder.", "У мене немає брата.", "keinen", "nicht", "kein"),
                g("Sie arbeitet heute ___.", "Вона сьогодні не працює.", "nicht", "kein", "keine"),
                g("Wir haben ___ Kinder.", "У нас немає дітей.", "keine", "kein", "nicht"),
                g("Das Essen ist ___ gut.", "Їжа не смачна.", "nicht", "kein", "keine"),
            ),
        ),
        TopicSpec(
            "Знахідний відмінок (Akkusativ)", "A2",
            """Akkusativ — відмінок прямого додатка (кого? що?), наприклад після haben, kaufen, sehen, brauchen, essen.
Змінюється лише артикль чоловічого роду:
• der → den, ein → einen, kein → keinen, mein → meinen: Ich kaufe den Tisch. Ich habe einen Bruder.
• die, das і множина не змінюються: Ich sehe die Frau. Er liest das Buch.
Прийменники für, ohne, durch, gegen, um завжди вимагають Akkusativ: für den Vater.""",
            listOf(
                ex("Ich brauche einen Stuhl.", "Мені потрібен стілець."),
                ex("Wir besuchen den Onkel.", "Ми відвідуємо дядька."),
                ex("Das Geschenk ist für meinen Vater.", "Подарунок для мого тата."),
            ),
            listOf(
                s("Wir brauchen einen Arzt.", "Нам потрібен лікар.", listOf("ein")),
                s("Sie sieht den Hund.", "Вона бачить собаку.", listOf("der")),
                s("Das Hemd ist für meinen Bruder.", "Сорочка для мого брата.", listOf("mein")),
                s("Kennst du den Mann?", "Ти знаєш того чоловіка?", listOf("der")),
            ),
            listOf(
                g("Ich habe ___ Hund.", "У мене є собака.", "einen", "ein", "eine"),
                g("Er kauft ___ Tisch.", "Він купує стіл.", "den", "der", "dem"),
                g("Wir sehen ___ Film.", "Ми дивимося фільм.", "einen", "ein", "einem"),
                g("Das ist für ___ Mutter.", "Це для моєї мами.", "meine", "meinen", "meiner"),
            ),
        ),
        TopicSpec(
            "Давальний відмінок (Dativ)", "A2",
            """Dativ — відмінок непрямого додатка (кому? чому?), а також після прийменників mit, nach, bei, von, zu, aus, seit.
Артиклі в Dativ:
• der і das → dem: mit dem Bus, mit dem Auto
• die → der: mit der Mutter
• множина → den, а іменник отримує -n: mit den Kindern
Неозначені: einem, einer. Злиття: zu dem → zum, zu der → zur, bei dem → beim, von dem → vom.
Деякі дієслова завжди вимагають Dativ: helfen, danken, gefallen, gehören: Ich helfe dem Kind.""",
            listOf(
                ex("Ich fahre mit dem Zug.", "Я їду потягом."),
                ex("Er wohnt bei seiner Tante.", "Він живе в тітки."),
                ex("Das Kleid gefällt mir.", "Ця сукня мені подобається."),
            ),
            listOf(
                s("Ich gehe zum Arzt.", "Я йду до лікаря.", listOf("zur")),
                s("Sie hilft ihrer Mutter.", "Вона допомагає своїй мамі.", listOf("ihre")),
                s("Wir fahren mit dem Bus.", "Ми їдемо автобусом.", listOf("den")),
                s("Das Buch gehört dem Lehrer.", "Книжка належить учителеві.", listOf("den")),
            ),
            listOf(
                g("Ich spiele mit ___ Kindern.", "Я граюся з дітьми.", "den", "die", "dem"),
                g("Wir gehen ___ Apotheke.", "Ми йдемо до аптеки.", "zur", "zum", "zu"),
                g("Sie dankt ___ Freund.", "Вона дякує другові.", "dem", "den", "der"),
                g("Ich komme aus ___ Ukraine.", "Я з України.", "der", "die", "dem"),
            ),
        ),
        TopicSpec(
            "Відносні речення (Relativsätze)", "B1",
            """Відносне речення уточнює іменник і відповідає українському «який, яка, яке».
Відносний займенник бере рід і число того іменника, до якого відноситься, а відмінок — за роллю в підрядному реченні:
• Nominativ: der, die, das, мн. die — Der Mann, der dort steht, ist mein Lehrer.
• Akkusativ: den, die, das, мн. die — Der Film, den ich gesehen habe, war gut.
• Dativ: dem, der, dem, мн. denen — Die Freundin, der ich helfe, heißt Anna.
Як і в усіх підрядних реченнях, відмінюване дієслово стоїть у кінці.""",
            listOf(
                ex("Das ist die Frau, die in Berlin wohnt.", "Це жінка, яка живе в Берліні."),
                ex("Der Kuchen, den du gebacken hast, ist lecker.", "Пиріг, який ти спік, смачний."),
                ex("Das Kind, dem ich helfe, ist sehr nett.", "Дитина, якій я допомагаю, дуже мила."),
            ),
            listOf(
                s("Das ist der Freund, der in Wien wohnt.", "Це друг, який живе у Відні.", listOf("den")),
                s("Wo ist das Buch, das ich gekauft habe?", "Де книжка, яку я купив?", listOf("die")),
                s("Die Stadt, die ich liebe, ist Lwiw.", "Місто, яке я люблю, — Львів.", listOf("das")),
                s("Der Mann, den wir gesehen haben, ist Arzt.", "Чоловік, якого ми бачили, — лікар.", listOf("dem")),
            ),
            listOf(
                g("Der Mann, ___ dort steht, ist mein Vater.", "Чоловік, який там стоїть, — мій батько.", "der", "den", "die"),
                g("Die Jacke, ___ ich gekauft habe, ist warm.", "Куртка, яку я купив, тепла.", "die", "der", "den"),
                g("Das Kind, ___ ich helfe, ist sieben.", "Дитині, якій я допомагаю, сім років.", "dem", "das", "den"),
                g("Der Film, ___ wir gesehen haben, war spannend.", "Фільм, який ми подивилися, був захопливим.", "den", "der", "dem"),
            ),
        ),
        TopicSpec(
            "Konjunktiv II: würde, hätte, wäre", "B1",
            """Konjunktiv II виражає бажання, ввічливе прохання і нереальну умову («якби…»).
• würde + інфінітив — для більшості дієслів: Ich würde gern reisen.
• hätte (від haben) і wäre (від sein): Ich hätte gern einen Kaffee. Wenn ich reich wäre, …
• könnte (від können) — ввічливе прохання: Könnten Sie mir helfen?
Нереальна умова: Wenn ich Zeit hätte, würde ich mehr lesen. — Якби я мав час, я читав би більше.""",
            listOf(
                ex("Ich würde gern nach Italien fahren.", "Я б охоче поїхав до Італії."),
                ex("Wenn ich Zeit hätte, würde ich dir helfen.", "Якби я мав час, я б тобі допоміг."),
                ex("Könnten Sie das Fenster schließen?", "Ви не могли б зачинити вікно?"),
            ),
            listOf(
                s("Ich hätte gern ein Wasser.", "Я б хотів води.", listOf("habe")),
                s("Könntest du mir helfen?", "Ти не міг би мені допомогти?", listOf("könnt")),
                s("Wenn ich reich wäre, würde ich reisen.", "Якби я був багатим, я б подорожував.", listOf("bin"),
                    listOf("Ich würde reisen, wenn ich reich wäre.")),
                s("Er würde gern Arzt werden.", "Він хотів би стати лікарем.", listOf("würdest")),
            ),
            listOf(
                g("Ich ___ gern einen Tee.", "Я б випив чаю.", "hätte", "habe", "wäre"),
                g("Wenn ich du ___, würde ich gehen.", "Якби я був тобою, я б пішов.", "wäre", "bin", "hätte"),
                g("___ Sie mir bitte helfen?", "Ви не могли б мені допомогти?", "Könnten", "Konnten", "Kann"),
                g("Wir ___ gern am Meer wohnen.", "Ми б хотіли жити біля моря.", "würden", "werden", "wären"),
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
                s("Mi madre trabaja en un hospital.", "Моя мати працює в лікарні.", listOf("trabajar")),
                s("Nosotros estudiamos en la biblioteca.", "Ми навчаємося в бібліотеці.", listOf("estudiar")),
                s("¿Hablas inglés?", "Ти розмовляєш англійською?", listOf("Hablo")),
                s("Ellos compran pan.", "Вони купують хліб.", listOf("comprar")),
            ),
            listOf(
                g("Yo ___ en Kiev.", "Я працюю в Києві.", "trabajo", "trabaja", "trabajas"),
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
                s("Voy a comprar pan.", "Я збираюся купити хліб.", listOf("Ir")),
                s("Ellos van a viajar a México.", "Вони збираються поїхати до Мексики.", listOf("vamos")),
                s("¿Vas a venir mañana?", "Ти прийдеш завтра?", listOf("Ir")),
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
                s("No me gusta el café.", "Мені не подобається кава.", listOf("gustan")),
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
                s("Esta semana he leído un libro.", "Цього тижня я прочитав книжку.", listOf("leer"),
                    listOf("He leído un libro esta semana.")),
                s("¿Has visto esta película?", "Ти бачив цей фільм?", listOf("vista")),
                s("Nunca hemos estado en México.", "Ми ніколи не були в Мексиці.", listOf("habemos")),
                s("Mis padres han vuelto a casa.", "Мої батьки повернулися додому.", listOf("volvido")),
            ),
            listOf(
                g("Hoy ___ comido paella.", "Сьогодні я їв паелью.", "he", "ha", "has"),
                g("¿Qué has ___ este fin de semana?", "Що ти робив на цих вихідних?", "hecho", "hacido", "hace"),
                g("Ellos ___ viajado mucho este año.", "Цього року вони багато подорожували.", "han", "ha", "hemos"),
                g("Todavía no he ___ la carta.", "Я ще не написав листа.", "escrito", "escribido", "escribo"),
            ),
        ),
        TopicSpec(
            "Дієслова на -er та -ir", "A1",
            """Правильні дієслова на -er (comer, beber, leer) і -ir (vivir, escribir, abrir) відмінюються так само, як на -ar: відкидаємо закінчення інфінітива і додаємо закінчення особи.
• comer: como, comes, come, comemos, coméis, comen
• vivir: vivo, vives, vive, vivimos, vivís, viven
Закінчення -er та -ir різняться лише у формах nosotros і vosotros: comemos / vivimos, coméis / vivís.""",
            listOf(
                ex("Como pan con queso.", "Я їм хліб із сиром."),
                ex("¿Dónde vives?", "Де ти живеш?"),
                ex("Mis padres leen mucho.", "Мої батьки багато читають."),
            ),
            listOf(
                s("Vivimos en una casa grande.", "Ми живемо у великому будинку.", listOf("vivemos")),
                s("Ella escribe una carta.", "Вона пише листа.", listOf("escribir")),
                s("¿Bebes café por la mañana?", "Ти п'єш каву вранці?", listOf("beber")),
                s("Ellos comen en la cocina.", "Вони їдять на кухні.", listOf("comer")),
            ),
            listOf(
                g("Yo ___ en Kiev.", "Я живу в Києві.", "vivo", "vive", "vives"),
                g("Nosotros ___ mucha agua.", "Ми п'ємо багато води.", "bebemos", "bebéis", "beben"),
                g("Tú ___ muy rápido.", "Ти дуже швидко читаєш.", "lees", "lee", "leo"),
                g("Vosotros ___ la ventana.", "Ви відчиняєте вікно.", "abrís", "abréis", "abren"),
            ),
        ),
        TopicSpec(
            "Tener і hay", "A1",
            """Дієслово tener («мати») неправильне: tengo, tienes, tiene, tenemos, tenéis, tienen.
Ним кажуть і про вік: Tengo veinte años. — Мені двадцять років.
Tener que + інфінітив означає «мусити»: Tengo que trabajar.
Hay — незмінна форма, що означає «є, знаходиться» (як англійське there is / there are): Hay un parque cerca. Hay dos camas en la habitación.
Після hay не вживають означеного артикля: Hay una farmacia aquí, але La farmacia está aquí.""",
            listOf(
                ex("Tengo dos hermanos.", "У мене двоє братів."),
                ex("¿Cuántos años tienes?", "Скільки тобі років?"),
                ex("Hay una mesa en la cocina.", "На кухні є стіл."),
            ),
            listOf(
                s("Mi hermana tiene un perro.", "У моєї сестри є собака.", listOf("tener")),
                s("Hay tres sillas en la habitación.", "У кімнаті три стільці.", listOf("están")),
                s("Tenemos que estudiar hoy.", "Сьогодні ми мусимо вчитися.", listOf("tener"),
                    listOf("Hoy tenemos que estudiar.")),
                s("¿Hay un banco cerca de aquí?", "Тут поблизу є банк?", listOf("está")),
            ),
            listOf(
                g("Yo ___ veinte años.", "Мені двадцять років.", "tengo", "tiene", "soy"),
                g("___ un supermercado en mi calle.", "На моїй вулиці є супермаркет.", "Hay", "Está", "Es"),
                g("Ellos ___ una casa grande.", "Вони мають великий будинок.", "tienen", "tenemos", "hay"),
                g("Tú ___ que descansar.", "Тобі треба відпочити.", "tienes", "tiene", "hay"),
            ),
        ),
        TopicSpec(
            "Pretérito indefinido: hablé, comí", "A2",
            """Pretérito indefinido — минулий час для завершених дій у завершений період: ayer, el año pasado, en 2020.
Правильні дієслова:
• -ar: hablé, hablaste, habló, hablamos, hablasteis, hablaron
• -er / -ir: comí, comiste, comió, comimos, comisteis, comieron
Часті неправильні: ir і ser → fui, fuiste, fue, fuimos, fuisteis, fueron; tener → tuve; hacer → hice, hizo; estar → estuve.
Порівняйте: Hoy he comido paella (pretérito perfecto: період ще триває) — Ayer comí paella (indefinido).""",
            listOf(
                ex("Ayer trabajé mucho.", "Учора я багато працював."),
                ex("El año pasado fuimos a Italia.", "Торік ми їздили до Італії."),
                ex("¿Qué hiciste el sábado?", "Що ти робив у суботу?"),
            ),
            listOf(
                s("Ayer compré una chaqueta.", "Учора я купив куртку.", listOf("compro"),
                    listOf("Compré una chaqueta ayer.")),
                s("Ella vivió en Madrid dos años.", "Вона два роки жила в Мадриді.", listOf("vive")),
                s("¿Dónde estuviste ayer?", "Де ти був учора?", listOf("estaste")),
                s("Mis amigos fueron al médico.", "Мої друзі ходили до лікаря.", listOf("fue")),
            ),
            listOf(
                g("Ayer yo ___ con mi madre.", "Учора я розмовляв з мамою.", "hablé", "habló", "hablo"),
                g("La semana pasada ellos ___ a Barcelona.", "Минулого тижня вони їздили до Барселони.", "fueron", "fue", "van"),
                g("¿Qué ___ tú el domingo?", "Що ти робив у неділю?", "hiciste", "hizo", "haces"),
                g("Anoche nosotros ___ pizza.", "Учора ввечері ми їли піцу.", "comimos", "comieron", "comió"),
            ),
        ),
        TopicSpec(
            "Зворотні дієслова", "A2",
            """Зворотні дієслова мають займенник se в інфінітиві: levantarse (вставати), llamarse (називатися), ducharse (приймати душ), acostarse (лягати спати).
Займенник змінюється за особами і стоїть перед дієсловом:
me levanto, te levantas, se levanta, nos levantamos, os levantáis, se levantan.
З інфінітивом займенник можна приєднати в кінці: Voy a ducharme = Me voy a duchar.""",
            listOf(
                ex("Me llamo Olena.", "Мене звати Олена."),
                ex("¿A qué hora te levantas?", "О котрій ти встаєш?"),
                ex("Nos acostamos a las once.", "Ми лягаємо спати об одинадцятій."),
            ),
            listOf(
                s("Me ducho por la mañana.", "Я приймаю душ уранці.", listOf("se")),
                s("Mi hermano se llama Pablo.", "Мого брата звати Пабло.", listOf("llamo")),
                s("¿A qué hora te acuestas?", "О котрій ти лягаєш спати?", listOf("me")),
                s("Nos levantamos muy temprano.", "Ми встаємо дуже рано.", listOf("se")),
            ),
            listOf(
                g("Yo ___ levanto a las siete.", "Я встаю о сьомій.", "me", "se", "te"),
                g("¿Cómo ___ llamas?", "Як тебе звати?", "te", "se", "me"),
                g("Ellos ___ acuestan tarde.", "Вони лягають спати пізно.", "se", "nos", "os"),
                g("Nosotros ___ duchamos después del gimnasio.", "Ми приймаємо душ після спортзалу.", "nos", "se", "os"),
            ),
        ),
        TopicSpec(
            "Pretérito imperfecto: era, vivía", "B1",
            """Pretérito imperfecto описує минуле як тло: звички («бувало»), опис людей і місць, дії, що тривали.
• -ar: hablaba, hablabas, hablaba, hablábamos, hablabais, hablaban
• -er / -ir: comía, comías, comía, comíamos, comíais, comían
Неправильних лише три: ser (era), ir (iba), ver (veía).
Часто вживається з виразами cuando era niño, siempre, todos los días, antes.
Imperfecto — тло, indefinido — подія на цьому тлі: Llovía cuando salí de casa.""",
            listOf(
                ex("Cuando era niño, vivía en el campo.", "Коли я був дитиною, я жив у селі."),
                ex("Antes iba al trabajo en autobús.", "Раніше я їздив на роботу автобусом."),
                ex("La casa era grande y tenía jardín.", "Будинок був великий і мав сад."),
            ),
            listOf(
                s("De niño jugaba en el bosque.", "У дитинстві я грався в лісі.", listOf("jugar")),
                s("Mi abuela siempre cocinaba los domingos.", "Моя бабуся завжди готувала по неділях.", listOf("cocinar")),
                s("Hacía sol cuando llegamos.", "Світило сонце, коли ми приїхали.", listOf("hacer"),
                    listOf("Cuando llegamos hacía sol.")),
                s("Antes teníamos un perro.", "Раніше в нас був собака.", listOf("tener"),
                    listOf("Teníamos un perro antes.")),
            ),
            listOf(
                g("Cuando ___ pequeño, vivía en Lviv.", "Коли я був малим, я жив у Львові.", "era", "fui", "soy"),
                g("Todos los veranos ___ a la playa.", "Щоліта ми їздили на пляж.", "íbamos", "fuimos", "vamos"),
                g("Mi abuelo ___ muy generoso.", "Мій дідусь був дуже щедрим.", "era", "eras", "eran"),
                g("Antes la gente no ___ el plástico.", "Раніше люди не переробляли пластик.", "reciclaba", "reciclé", "recicla"),
            ),
        ),
        TopicSpec(
            "Займенники lo, la, le", "B1",
            """Займенники-додатки замінюють іменник, щоб не повторювати його:
• прямий додаток (кого? що?): lo (чоловічий рід), la (жіночий рід), los, las: ¿Ves el bosque? — Sí, lo veo.
• непрямий додаток (кому?): le, les: Le escribo una carta a mi madre.
Займенник стоїть перед відмінюваним дієсловом: Lo compro. З інфінітивом його можна приєднати в кінці: Voy a comprarlo.
Якщо поруч опиняються le / les і lo / la, то le / les стає se: Se lo doy (а не «le lo doy»).""",
            listOf(
                ex("¿Conoces a Marta? — Sí, la conozco.", "Ти знаєш Марту? — Так, знаю."),
                ex("Le doy un regalo a mi padre.", "Я даю подарунок батькові."),
                ex("Este libro es bueno, ¿lo quieres?", "Ця книжка хороша, хочеш її?"),
            ),
            listOf(
                s("El vestido es bonito, lo compro.", "Сукня гарна, я її куплю.", listOf("la")),
                s("Le escribo un mensaje a mi amiga.", "Я пишу повідомлення подрузі.", listOf("La")),
                s("Voy a llamarla mañana.", "Я подзвоню їй завтра.", listOf("lo")),
                s("Se lo doy a mi hermano.", "Я даю це братові.", listOf("le")),
            ),
            listOf(
                g("¿Tienes el pasaporte? — Sí, ___ tengo.", "Маєш паспорт? — Так, маю.", "lo", "la", "le"),
                g("¿Dónde está la chaqueta? — No ___ veo.", "Де куртка? — Не бачу її.", "la", "lo", "le"),
                g("___ doy las gracias a mis profesores.", "Я дякую своїм учителям.", "Les", "Los", "Las"),
                g("Compré flores y ___ di a mi madre.", "Я купив квіти й подарував їх мамі.", "se las", "le las", "las le"),
            ),
        ),
    )

    private val byCourse = listOf("en" to english, "de" to german, "es" to spanish)

    val topics: List<GrammarTopicDto> = byCourse.flatMapIndexed { ci, (code, specs) ->
        val order = SeedData.levelOrder(specs.map { it.level })
        specs.mapIndexed { ti, t ->
            val topicId = (ci + 1) * 100L + 50 + (ti + 1)
            GrammarTopicDto(
                id = topicId,
                courseCode = code,
                orderIndex = order[ti],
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
        }.sortedBy { it.orderIndex }
    }

    fun topicsFor(courseCode: String): List<GrammarTopicDto> = topics.filter { it.courseCode == courseCode }

    /** Курс, до якого належить урок або граматична тема (для синхронізації результатів). */
    fun courseOf(id: Long): String? =
        topics.firstOrNull { it.id == id }?.courseCode ?: SeedData.lessons.firstOrNull { it.id == id }?.courseCode
}
