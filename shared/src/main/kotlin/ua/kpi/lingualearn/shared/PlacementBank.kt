package ua.kpi.lingualearn.shared

/**
 * Банк завдань тесту рівня для англійської, німецької та іспанської.
 * На кожен рівень A1–B2 по 8 завдань: 3 на граматику, 2 на лексику в контексті,
 * 2 на розуміння речення і 1 на читання короткого тексту.
 * Перший варіант відповіді в описі завжди правильний; під час генерації варіанти перемішуються.
 */
object PlacementBank {

    const val GAP = "GAP"
    const val WORD = "WORD"
    const val MEANING = "MEANING"
    const val READING = "READING"

    fun instructionFor(kind: String): String = when (kind) {
        GAP -> "Оберіть правильну граматичну форму"
        WORD -> "Оберіть слово, яке підходить за змістом"
        MEANING -> "Що означає це речення?"
        else -> "Прочитайте текст і дайте відповідь"
    }

    private class Q(val kind: String, val prompt: String, val options: List<String>, val context: String = "")

    private fun gap(prompt: String, vararg options: String) = Q(GAP, prompt, options.toList())
    private fun word(prompt: String, vararg options: String) = Q(WORD, prompt, options.toList())
    private fun meaning(prompt: String, vararg options: String) = Q(MEANING, prompt, options.toList())
    private fun reading(text: String, question: String, vararg options: String) = Q(READING, question, options.toList(), text)

    private val en: Map<CefrLevel, List<Q>> = mapOf(
        CefrLevel.A1 to listOf(
            gap("She ___ a teacher.", "is", "am", "are", "be"),
            gap("I ___ two brothers.", "have", "has", "having", "am have"),
            gap("___ you like coffee?", "Do", "Does", "Are", "Is"),
            word("I'm hungry. Let's ___ something.", "eat", "sleep", "read", "wash"),
            word("It's cold outside. Put on your ___.", "coat", "spoon", "window", "chair"),
            meaning("Where is the station?", "Де вокзал?", "Коли прибуває потяг?", "Це вокзал?", "Як дістатися додому?"),
            meaning("My sister is ten years old.", "Моїй сестрі десять років.", "У мене десять сестер.",
                "Моя сестра прийде о десятій.", "Моя сестра вчиться десять років."),
            reading("Tom lives in London. He works in a bank. Every morning he goes to work by bus.",
                "Як Том добирається на роботу?", "Автобусом", "Метро", "Пішки", "Велосипедом"),
        ),
        CefrLevel.A2 to listOf(
            gap("Yesterday we ___ to the cinema.", "went", "go", "have gone", "goes"),
            gap("This book is ___ than that one.", "more interesting", "interestinger", "most interesting", "the more interesting"),
            gap("There isn't ___ milk in the fridge.", "any", "some", "many", "a"),
            word("Could you ___ me the salt, please?", "pass", "say", "spend", "carry"),
            word("I missed the bus, so I was ___ for work.", "late", "early", "quick", "near"),
            meaning("I've never been to Spain.", "Я ніколи не був в Іспанії.", "Я ніколи не поїду до Іспанії.",
                "Я давно не був в Іспанії.", "Я був в Іспанії один раз."),
            meaning("How long does it take to get there?", "Скільки часу займає дорога туди?", "Коли ми туди поїдемо?",
                "Скільки коштує квиток туди?", "Як довго ти там був?"),
            reading("Dear Anna, thank you for the invitation! Unfortunately, I can't come on Saturday because my parents are visiting me. Can we meet next week? Kate",
                "Чому Кейт не прийде в суботу?", "До неї приїжджають батьки", "Вона захворіла", "Вона працює", "Вона їде у відпустку"),
        ),
        CefrLevel.B1 to listOf(
            gap("If it rains tomorrow, we ___ at home.", "will stay", "would stay", "stayed", "are staying to"),
            gap("I ___ here since 2020.", "have lived", "live", "am living", "lived"),
            gap("The letter ___ yesterday.", "was sent", "sent", "has sent", "is sending"),
            word("She ___ up smoking last year.", "gave", "put", "took", "made"),
            word("Can you ___ care of my cat while I'm away?", "take", "make", "do", "have"),
            meaning("I'm used to getting up early.", "Я звик рано вставати.", "Раніше я рано вставав.",
                "Я мушу рано вставати.", "Я хочу рано вставати."),
            meaning("You'd better see a doctor.", "Тобі краще піти до лікаря.", "Ти вже був у лікаря.",
                "Тобі не треба до лікаря.", "Ти став кращим лікарем."),
            reading("Remote work has become popular in recent years. Many employees say they save time because they don't have to commute. However, some feel lonely and miss talking to colleagues.",
                "Який недолік віддаленої роботи згадано в тексті?", "Деякі люди почуваються самотніми",
                "Люди витрачають більше часу на дорогу", "Зарплати стали меншими", "Колеги заважають працювати"),
        ),
        CefrLevel.B2 to listOf(
            gap("If I ___ about the traffic, I would have left earlier.", "had known", "knew", "would know", "have known"),
            gap("She suggested ___ a taxi.", "taking", "to take", "take", "us take to"),
            gap("Hardly ___ the house when it started to rain.", "had we left", "we had left", "we left", "have we left"),
            word("The new law will ___ effect next month.", "take", "make", "get", "come"),
            word("Despite the ___ evidence, the jury remained unconvinced.", "overwhelming", "overlooking", "overflowing", "overcoming"),
            meaning("I wish I hadn't said that.", "Шкода, що я це сказав.", "Я хотів би це сказати.",
                "Я не хочу цього казати.", "Я сподіваюся, що не сказав цього."),
            meaning("It's no use complaining.", "Немає сенсу скаржитися.", "Скаржитися заборонено.",
                "Ніхто не скаржиться.", "Скарги нікому не потрібні, крім мене."),
            reading("Although the city council promised to reduce traffic, the number of cars in the centre has actually risen. Critics argue that the new car parks built last year have only encouraged people to drive.",
                "Що, на думку критиків, спричинило проблему?", "Нові парковки заохочують їздити автомобілем",
                "Міська рада скоротила кількість автобусів", "У центрі побудували забагато доріг", "Люди переїхали жити в центр"),
        ),
    )

    private val de: Map<CefrLevel, List<Q>> = mapOf(
        CefrLevel.A1 to listOf(
            gap("Ich ___ aus der Ukraine.", "komme", "kommst", "kommt", "kommen"),
            gap("Das ist ___ Tisch.", "ein", "eine", "einen", "einem"),
            gap("___ wohnst du? In Kyjiw.", "Wo", "Wer", "Was", "Welche"),
            word("Ich habe Durst. Ich möchte etwas ___.", "trinken", "schlafen", "schreiben", "waschen"),
            word("Am Morgen sage ich: Guten ___!", "Morgen", "Nacht", "Abend", "Woche"),
            meaning("Wie spät ist es?", "Котра година?", "Як справи?", "Скільки це коштує?", "Чи вже пізно?"),
            meaning("Ich heiße Anna und bin zwanzig Jahre alt.", "Мене звати Анна, мені двадцять років.",
                "Анна має двадцять років досвіду.", "Я знаю Анну двадцять років.", "Мене звати Анна, я живу на двадцятій вулиці."),
            reading("Max wohnt in Berlin. Er ist Student. Am Wochenende spielt er Fußball mit Freunden.",
                "Що Макс робить у вихідні?", "Грає у футбол з друзями", "Працює в університеті", "Їздить до батьків", "Читає книжки"),
        ),
        CefrLevel.A2 to listOf(
            gap("Gestern ___ ich ins Kino gegangen.", "bin", "habe", "hat", "ist"),
            gap("Ich gebe ___ Mutter ein Geschenk.", "meiner", "meine", "meinen", "mein"),
            gap("Ich lerne Deutsch, ___ ich in Deutschland arbeiten möchte.", "weil", "deshalb", "denn", "und"),
            word("Der Zug hat Verspätung. Wir müssen noch zehn Minuten ___.", "warten", "verlieren", "vergessen", "verkaufen"),
            word("Kannst du mir bitte das Salz ___?", "geben", "nehmen", "sagen", "helfen"),
            meaning("Ich war noch nie in Österreich.", "Я ніколи не був в Австрії.", "Я ще не поїхав до Австрії.",
                "Я був в Австрії недавно.", "Я ніколи не поїду до Австрії."),
            meaning("Darf ich hier rauchen?", "Чи можна тут палити?", "Ви тут палите?", "Тут заборонено палити.", "Де можна купити цигарки?"),
            reading("Liebe Oma, vielen Dank für das Paket! Leider kann ich am Sonntag nicht kommen, weil ich am Montag eine Prüfung habe. Ich besuche dich nächste Woche. Deine Lisa",
                "Чому Ліза не прийде в неділю?", "У неї в понеділок іспит", "Вона захворіла", "Вона працює", "Вона їде у відпустку"),
        ),
        CefrLevel.B1 to listOf(
            gap("Wenn ich mehr Zeit ___, würde ich mehr reisen.", "hätte", "habe", "hatte", "gehabt"),
            gap("Das ist der Mann, ___ ich gestern getroffen habe.", "den", "der", "dem", "dessen"),
            gap("Ich freue mich schon ___ den Urlaub.", "auf", "an", "mit", "zu"),
            word("Er hat sich um die Stelle als Ingenieur ___.", "beworben", "beschwert", "erinnert", "verlassen"),
            word("Mein Pass ist abgelaufen. Ich muss ihn ___ lassen.", "verlängern", "verlieren", "vergessen", "verkaufen"),
            meaning("Es kommt darauf an.", "Це залежить від обставин.", "Це вже приїхало.", "Це стосується мене.", "Він скоро прийде."),
            meaning("Ich habe keine Lust, heute zu kochen.", "Мені не хочеться сьогодні готувати.", "Я не вмію готувати.",
                "Сьогодні мені не можна готувати.", "Я не маю продуктів, щоб сьогодні готувати."),
            reading("Immer mehr Menschen in Deutschland fahren mit dem Fahrrad zur Arbeit. Das ist gesund und billig. Allerdings fehlen in vielen Städten noch sichere Radwege.",
                "Яку проблему згадано в тексті?", "Бракує безпечних велодоріжок", "Велосипеди дуже дорогі",
                "Їзда на велосипеді шкодить здоров'ю", "На роботі немає де залишити велосипед"),
        ),
        CefrLevel.B2 to listOf(
            gap("Das Rathaus ___ im Jahr 1900 gebaut.", "wurde", "hat", "hatte", "würde"),
            gap("___ des schlechten Wetters fand das Konzert statt.", "Trotz", "Obwohl", "Weil", "Damit"),
            gap("Je mehr ich übe, ___ besser spreche ich.", "desto", "als", "wie", "dann"),
            word("Wegen der Krise hat die Firma beschlossen, 200 Stellen ___.", "abzubauen", "abzuschreiben", "auszuziehen", "einzuschlafen"),
            word("Diese Entscheidung hat weitreichende ___ für die ganze Region.", "Folgen", "Fehler", "Farben", "Fächer"),
            meaning("Das ist nicht mein Bier.", "Це не моя справа.", "Я не п'ю пива.", "Це пиво не моє.", "Мені це не до смаку."),
            meaning("Er hat den Nagel auf den Kopf getroffen.", "Він влучив у саму суть.", "Він поранив собі голову.",
                "Він забив цвях у стіну.", "Він втратив голову."),
            reading("Obwohl die Regierung versprochen hat, die Mieten zu begrenzen, sind die Preise in den Großstädten weiter gestiegen. Experten meinen, dass vor allem zu wenige neue Wohnungen gebaut werden.",
                "Яку причину називають експерти?", "Будують замало нового житла", "Уряд підвищив податки",
                "Люди переїжджають у села", "Квартири стали більшими"),
        ),
    )

    private val es: Map<CefrLevel, List<Q>> = mapOf(
        CefrLevel.A1 to listOf(
            gap("Yo ___ estudiante.", "soy", "es", "eres", "estoy"),
            gap("Nosotros ___ en Kyiv.", "vivimos", "vivo", "viven", "vivís"),
            gap("Me ___ el chocolate.", "gusta", "gusto", "gustan", "gustas"),
            word("Tengo sed. Quiero ___ agua.", "beber", "comer", "leer", "dormir"),
            word("Por la noche digo: Buenas ___.", "noches", "días", "mañanas", "semanas"),
            meaning("¿Cuánto cuesta?", "Скільки це коштує?", "Котра година?", "Скільки тобі років?", "Де це?"),
            meaning("Mi hermano tiene doce años.", "Моєму братові дванадцять років.", "У мене дванадцять братів.",
                "Мій брат прийде о дванадцятій.", "У мого брата дванадцять друзів."),
            reading("Lucía vive en Madrid. Trabaja en un hospital. Los domingos come con su familia.",
                "Що Лусія робить у неділю?", "Обідає з родиною", "Працює в лікарні", "Їде до Мадрида", "Ходить у кіно"),
        ),
        CefrLevel.A2 to listOf(
            gap("Ayer ___ al cine con mis amigos.", "fui", "voy", "iré", "fue"),
            gap("Mañana voy ___ visitar a mis abuelos.", "a", "de", "en", "por"),
            gap("Esta película es ___ interesante que la otra.", "más", "tan", "muy", "mucho"),
            word("¿Me ___ la sal, por favor?", "pasas", "dices", "vas", "sales"),
            word("El tren llega tarde. Tenemos que ___ diez minutos.", "esperar", "perder", "olvidar", "vender"),
            meaning("Nunca he estado en México.", "Я ніколи не був у Мексиці.", "Я ніколи не поїду до Мексики.",
                "Я був у Мексиці один раз.", "Я давно не був у Мексиці."),
            meaning("¿Se puede pagar con tarjeta?", "Можна заплатити карткою?", "Де можна купити картку?",
                "Ви приймаєте готівку?", "Скільки коштує картка?"),
            reading("Hola, Carmen: gracias por la invitación. No puedo ir el sábado porque tengo un examen el lunes. ¿Quedamos la próxima semana? Un beso, Pablo.",
                "Чому Пабло не прийде в суботу?", "У нього в понеділок іспит", "Він захворів", "Він працює в суботу", "Він їде у відпустку"),
        ),
        CefrLevel.B1 to listOf(
            gap("Espero que mañana ___ buen tiempo.", "haga", "hace", "hará", "hizo"),
            gap("Cuando ___ niño, vivía en el campo.", "era", "soy", "sería", "seré"),
            gap("Si tengo tiempo, te ___ esta tarde.", "llamaré", "llamaría", "llamara", "llamé"),
            word("Camarero, ¿nos puede traer la ___, por favor? Queremos pagar.", "cuenta", "carta", "cama", "cuenca"),
            word("Se me olvidó la ___ y no pude entrar en casa.", "llave", "mesa", "cama", "ventana"),
            meaning("Echo de menos a mi familia.", "Я сумую за родиною.", "Я рідко бачу родину.",
                "Я посварився з родиною.", "Моя родина менша, ніж раніше."),
            meaning("Acabo de llegar.", "Я щойно прийшов.", "Я скоро прийду.", "Я нарешті закінчив.", "Я вже йду."),
            reading("Cada vez más jóvenes españoles se van a vivir al extranjero. Muchos dicen que allí encuentran trabajo más fácilmente, aunque echan de menos la comida y a sus familias.",
                "Чому молоді іспанці їдуть за кордон?", "Там легше знайти роботу", "Там смачніша їжа",
                "Там живуть їхні родини", "Там дешевше навчання"),
        ),
        CefrLevel.B2 to listOf(
            gap("Si hubiera sabido la verdad, no ___ venido.", "habría", "había", "he", "haya"),
            gap("No conozco a nadie que ___ hablar japonés.", "sepa", "sabe", "sabía", "sabrá"),
            gap("Aunque ___ mucho, no aprobó el examen.", "estudió", "estudie", "estudiará", "estudiar"),
            word("Hay que tomar ___ urgentes contra el cambio climático.", "medidas", "medias", "metas", "mesas"),
            word("El proyecto se llevó a ___ sin problemas.", "cabo", "cabeza", "casa", "cara"),
            meaning("No hay mal que por bien no venga.", "Нема лиха без добра.", "Біда не приходить сама.",
                "Добро не приходить саме.", "Зло завжди повертається."),
            meaning("Me da igual.", "Мені байдуже.", "Мені дали те саме.", "Я з тобою згоден.", "Мені однаково погано."),
            reading("Aunque el ayuntamiento prometió mejorar el transporte público, muchos vecinos siguen usando el coche. Según una encuesta, la razón principal es que los autobuses no pasan con suficiente frecuencia.",
                "Яка головна причина, згідно з опитуванням?", "Автобуси ходять недостатньо часто", "Квитки занадто дорогі",
                "Мерія заборонила автомобілі", "Мешканці переїхали за місто"),
        ),
    )

    private val banks = mapOf("en" to en, "de" to de, "es" to es)

    /** Усі завдання курсу. Ідентифікатор: номер курсу * 1000 + номер рівня * 100 + номер завдання. */
    fun questionsFor(courseCode: String): List<PlacementQuestionDto> {
        val bank = banks[courseCode] ?: return emptyList()
        val courseIndex = banks.keys.indexOf(courseCode) + 1
        return bank.flatMap { (level, items) ->
            items.mapIndexed { i, q ->
                PlacementQuestionDto(
                    id = courseIndex * 1000L + (level.ordinal + 1) * 100L + i + 1,
                    prompt = q.prompt,
                    options = q.options,
                    correctIndex = 0,
                    level = level.name,
                    kind = q.kind,
                    instruction = instructionFor(q.kind),
                    context = q.context,
                )
            }
        }
    }
}
