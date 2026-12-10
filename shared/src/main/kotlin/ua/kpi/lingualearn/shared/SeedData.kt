package ua.kpi.lingualearn.shared

/**
 * Початковий навчальний контент (курси, уроки, слова).
 *
 * Сервер заповнює ним базу даних при першому запуску, а мобільний застосунок
 * використовує як резервне джерело, якщо сервер недоступний (офлайн-режим).
 * Ідентифікатори детерміновані, тому записи на сервері і в локальній БД збігаються.
 */
object SeedData {

    private class LessonSpec(val title: String, val topic: String, val level: String, val words: List<Array<String>>)

    private fun w(term: String, translation: String, transcription: String = "", example: String = "") =
        arrayOf(term, translation, transcription, example)

    private val english = listOf(
        LessonSpec("Привітання", "Greetings", "A1", listOf(
            w("hello", "привіт", "/həˈləʊ/", "Hello, how are you?"),
            w("goodbye", "до побачення", "/ɡʊdˈbaɪ/", "Goodbye, see you tomorrow."),
            w("please", "будь ласка", "/pliːz/", "Can you help me, please?"),
            w("thank you", "дякую", "/ˈθæŋk juː/", "Thank you for your help."),
            w("sorry", "вибачте", "/ˈsɒri/", "Sorry, I am late."),
            w("yes", "так", "/jes/", "Yes, I agree."),
            w("no", "ні", "/nəʊ/", "No, thank you."),
            w("friend", "друг", "/frend/", "She is my best friend."),
        )),
        LessonSpec("Сім'я", "Family", "A1", listOf(
            w("mother", "мати", "/ˈmʌðə/", "My mother is a doctor."),
            w("father", "батько", "/ˈfɑːðə/", "His father works in Kyiv."),
            w("sister", "сестра", "/ˈsɪstə/", "I have one sister."),
            w("brother", "брат", "/ˈbrʌðə/", "My brother plays football."),
            w("son", "син", "/sʌn/", "Their son is five years old."),
            w("daughter", "донька", "/ˈdɔːtə/", "Her daughter likes music."),
            w("grandmother", "бабуся", "/ˈɡrænmʌðə/", "My grandmother bakes bread."),
            w("family", "сім'я", "/ˈfæməli/", "We are a big family."),
        )),
        LessonSpec("Їжа", "Food", "A1", listOf(
            w("bread", "хліб", "/bred/", "I buy fresh bread every day."),
            w("water", "вода", "/ˈwɔːtə/", "A glass of water, please."),
            w("apple", "яблуко", "/ˈæpl/", "An apple a day keeps the doctor away."),
            w("milk", "молоко", "/mɪlk/", "Do you drink milk?"),
            w("cheese", "сир", "/tʃiːz/", "This cheese is from France."),
            w("egg", "яйце", "/eɡ/", "I eat an egg for breakfast."),
            w("soup", "суп", "/suːp/", "The soup is hot."),
            w("tea", "чай", "/tiː/", "Would you like some tea?"),
        )),
        LessonSpec("Місто", "City", "A2", listOf(
            w("street", "вулиця", "/striːt/", "The shop is on this street."),
            w("station", "вокзал", "/ˈsteɪʃn/", "The train leaves the station at six."),
            w("library", "бібліотека", "/ˈlaɪbrəri/", "I study in the library."),
            w("hospital", "лікарня", "/ˈhɒspɪtl/", "The hospital is near the park."),
            w("bridge", "міст", "/brɪdʒ/", "We walked across the bridge."),
            w("square", "площа", "/skweə/", "There is a concert in the main square."),
            w("market", "ринок", "/ˈmɑːkɪt/", "She buys vegetables at the market."),
            w("museum", "музей", "/mjuˈziːəm/", "The museum opens at ten."),
        )),
        LessonSpec("Подорожі", "Travel", "A2", listOf(
            w("ticket", "квиток", "/ˈtɪkɪt/", "I need a ticket to Lviv."),
            w("luggage", "багаж", "/ˈlʌɡɪdʒ/", "My luggage is too heavy."),
            w("passport", "паспорт", "/ˈpɑːspɔːt/", "Show your passport, please."),
            w("journey", "подорож", "/ˈdʒɜːni/", "The journey took three hours."),
            w("airport", "аеропорт", "/ˈeəpɔːt/", "We arrived at the airport early."),
            w("departure", "відправлення", "/dɪˈpɑːtʃə/", "Departure is at 9:40."),
            w("arrival", "прибуття", "/əˈraɪvl/", "Check the arrival time."),
            w("booking", "бронювання", "/ˈbʊkɪŋ/", "I made a hotel booking."),
        )),
        LessonSpec("Робота і навчання", "Work and study", "B1", listOf(
            w("deadline", "крайній термін", "/ˈdedlaɪn/", "The deadline is next Friday."),
            w("experience", "досвід", "/ɪkˈspɪəriəns/", "She has a lot of experience."),
            w("requirement", "вимога", "/rɪˈkwaɪəmənt/", "English is a requirement for this job."),
            w("achievement", "досягнення", "/əˈtʃiːvmənt/", "Graduation is a big achievement."),
            w("knowledge", "знання", "/ˈnɒlɪdʒ/", "Knowledge is power."),
            w("research", "дослідження", "/rɪˈsɜːtʃ/", "He does research in energy."),
            w("employee", "працівник", "/ɪmˈplɔɪiː/", "The company has 200 employees."),
            w("improve", "покращувати", "/ɪmˈpruːv/", "I want to improve my English."),
        )),
    )

    private val german = listOf(
        LessonSpec("Привітання", "Begrüßung", "A1", listOf(
            w("Hallo", "привіт", "[ˈhalo]", "Hallo, wie geht's?"),
            w("Tschüss", "бувай", "[tʃʏs]", "Tschüss, bis morgen!"),
            w("Danke", "дякую", "[ˈdaŋkə]", "Danke für die Hilfe."),
            w("Bitte", "будь ласка", "[ˈbɪtə]", "Ein Wasser, bitte."),
            w("Entschuldigung", "вибачте", "[ɛntˈʃʊldɪɡʊŋ]", "Entschuldigung, wo ist der Bahnhof?"),
            w("Ja", "так", "[jaː]", "Ja, gerne."),
            w("Nein", "ні", "[naɪ̯n]", "Nein, danke."),
            w("der Freund", "друг", "[fʁɔɪ̯nt]", "Er ist mein Freund."),
        )),
        LessonSpec("Сім'я", "Familie", "A1", listOf(
            w("die Mutter", "мати", "[ˈmʊtɐ]", "Meine Mutter ist Lehrerin."),
            w("der Vater", "батько", "[ˈfaːtɐ]", "Mein Vater kocht gern."),
            w("die Schwester", "сестра", "[ˈʃvɛstɐ]", "Ich habe eine Schwester."),
            w("der Bruder", "брат", "[ˈbʁuːdɐ]", "Mein Bruder ist älter."),
            w("das Kind", "дитина", "[kɪnt]", "Das Kind spielt im Garten."),
            w("die Tochter", "донька", "[ˈtɔxtɐ]", "Ihre Tochter studiert."),
            w("der Sohn", "син", "[zoːn]", "Sein Sohn heißt Max."),
            w("die Familie", "сім'я", "[faˈmiːli̯ə]", "Meine Familie ist groß."),
        )),
        LessonSpec("Їжа", "Essen", "A1", listOf(
            w("das Brot", "хліб", "[bʁoːt]", "Das Brot ist frisch."),
            w("das Wasser", "вода", "[ˈvasɐ]", "Ich trinke Wasser."),
            w("der Apfel", "яблуко", "[ˈapfl̩]", "Der Apfel ist rot."),
            w("die Milch", "молоко", "[mɪlç]", "Die Milch ist kalt."),
            w("der Käse", "сир", "[ˈkɛːzə]", "Ich mag Käse."),
            w("das Ei", "яйце", "[aɪ̯]", "Ein Ei zum Frühstück."),
            w("die Suppe", "суп", "[ˈzʊpə]", "Die Suppe ist heiß."),
            w("der Tee", "чай", "[teː]", "Möchtest du Tee?"),
        )),
        LessonSpec("Місто", "Stadt", "A2", listOf(
            w("die Straße", "вулиця", "[ˈʃtʁaːsə]", "Die Straße ist lang."),
            w("der Bahnhof", "вокзал", "[ˈbaːnhoːf]", "Der Bahnhof ist dort."),
            w("die Bibliothek", "бібліотека", "[biblioˈteːk]", "Ich lerne in der Bibliothek."),
            w("das Krankenhaus", "лікарня", "[ˈkʁaŋkn̩haʊ̯s]", "Das Krankenhaus ist neu."),
            w("die Brücke", "міст", "[ˈbʁʏkə]", "Die Brücke ist alt."),
            w("der Platz", "площа", "[plats]", "Wir treffen uns am Platz."),
            w("der Markt", "ринок", "[maʁkt]", "Der Markt ist am Samstag."),
            w("das Museum", "музей", "[muˈzeːʊm]", "Das Museum ist geschlossen."),
        )),
        LessonSpec("Подорожі", "Reisen", "A2", listOf(
            w("die Fahrkarte", "квиток", "[ˈfaːɐ̯kaʁtə]", "Ich brauche eine Fahrkarte nach Berlin."),
            w("der Koffer", "валіза", "[ˈkɔfɐ]", "Mein Koffer ist sehr schwer."),
            w("der Flughafen", "аеропорт", "[ˈfluːkhaːfn̩]", "Der Flughafen ist weit weg."),
            w("der Reisepass", "паспорт", "[ˈʁaɪ̯zəpas]", "Hast du deinen Reisepass?"),
            w("das Hotel", "готель", "[hoˈtɛl]", "Das Hotel liegt im Zentrum."),
            w("der Zug", "потяг", "[tsuːk]", "Der Zug fährt um acht Uhr."),
            w("die Karte", "мапа", "[ˈkaʁtə]", "Wir brauchen eine Karte der Stadt."),
            w("der Urlaub", "відпустка", "[ˈuːɐ̯laʊ̯p]", "Im Sommer machen wir Urlaub."),
        )),
        LessonSpec("Робота і навчання", "Arbeit und Studium", "B1", listOf(
            w("die Erfahrung", "досвід", "[ɛɐ̯ˈfaːʁʊŋ]", "Sie hat viel Erfahrung."),
            w("die Bewerbung", "заява на роботу", "[bəˈvɛʁbʊŋ]", "Ich schreibe eine Bewerbung."),
            w("der Kollege", "колега", "[kɔˈleːɡə]", "Mein Kollege hilft mir oft."),
            w("die Prüfung", "іспит", "[ˈpʁyːfʊŋ]", "Die Prüfung ist am Montag."),
            w("das Gehalt", "зарплата", "[ɡəˈhalt]", "Das Gehalt ist gut."),
            w("die Vorlesung", "лекція", "[ˈfoːɐ̯leːzʊŋ]", "Die Vorlesung beginnt um neun."),
            w("der Termin", "зустріч, запис", "[tɛʁˈmiːn]", "Ich habe morgen einen Termin."),
            w("verbessern", "покращувати", "[fɛɐ̯ˈbɛsɐn]", "Ich will mein Deutsch verbessern."),
        )),
    )

    private val spanish = listOf(
        LessonSpec("Привітання", "Saludos", "A1", listOf(
            w("hola", "привіт", "[ˈola]", "¡Hola! ¿Qué tal?"),
            w("adiós", "до побачення", "[aˈðjos]", "Adiós, hasta mañana."),
            w("gracias", "дякую", "[ˈɡɾaθjas]", "Muchas gracias."),
            w("por favor", "будь ласка", "[poɾ faˈβoɾ]", "Un café, por favor."),
            w("perdón", "вибачте", "[peɾˈðon]", "Perdón, no entiendo."),
            w("sí", "так", "[si]", "Sí, claro."),
            w("no", "ні", "[no]", "No, gracias."),
            w("el amigo", "друг", "[aˈmiɣo]", "Él es mi amigo."),
        )),
        LessonSpec("Сім'я", "Familia", "A1", listOf(
            w("la madre", "мати", "[ˈmaðɾe]", "Mi madre es médica."),
            w("el padre", "батько", "[ˈpaðɾe]", "Mi padre trabaja mucho."),
            w("la hermana", "сестра", "[eɾˈmana]", "Tengo una hermana."),
            w("el hermano", "брат", "[eɾˈmano]", "Mi hermano es alto."),
            w("el hijo", "син", "[ˈixo]", "Su hijo tiene cinco años."),
            w("la hija", "донька", "[ˈixa]", "Su hija canta bien."),
            w("la abuela", "бабуся", "[aˈβwela]", "Mi abuela vive en el pueblo."),
            w("la familia", "сім'я", "[faˈmilja]", "Mi familia es grande."),
        )),
        LessonSpec("Їжа", "Comida", "A1", listOf(
            w("el pan", "хліб", "[pan]", "El pan está fresco."),
            w("el agua", "вода", "[ˈaɣwa]", "Un vaso de agua, por favor."),
            w("la manzana", "яблуко", "[manˈθana]", "La manzana es verde."),
            w("la leche", "молоко", "[ˈletʃe]", "Bebo leche por la mañana."),
            w("el queso", "сир", "[ˈkeso]", "Me gusta el queso."),
            w("el huevo", "яйце", "[ˈweβo]", "Como un huevo."),
            w("la sopa", "суп", "[ˈsopa]", "La sopa está caliente."),
            w("el té", "чай", "[te]", "¿Quieres té?"),
        )),
        LessonSpec("Місто", "Ciudad", "A2", listOf(
            w("la calle", "вулиця", "[ˈkaʎe]", "La tienda está en esta calle."),
            w("la estación", "вокзал", "[estaˈθjon]", "La estación está cerca."),
            w("la biblioteca", "бібліотека", "[biβljoˈteka]", "Estudio en la biblioteca."),
            w("el hospital", "лікарня", "[ospiˈtal]", "El hospital es nuevo."),
            w("el puente", "міст", "[ˈpwente]", "El puente es muy antiguo."),
            w("la plaza", "площа", "[ˈplaθa]", "Hay un concierto en la plaza."),
            w("el mercado", "ринок", "[meɾˈkaðo]", "Compro fruta en el mercado."),
            w("el museo", "музей", "[muˈseo]", "El museo abre a las diez."),
        )),
        LessonSpec("Подорожі", "Viajes", "A2", listOf(
            w("el billete", "квиток", "[biˈʎete]", "Necesito un billete a Madrid."),
            w("la maleta", "валіза", "[maˈleta]", "Mi maleta es muy pesada."),
            w("el aeropuerto", "аеропорт", "[aeɾoˈpweɾto]", "El aeropuerto está lejos."),
            w("el pasaporte", "паспорт", "[pasaˈpoɾte]", "¿Tienes tu pasaporte?"),
            w("el hotel", "готель", "[oˈtel]", "El hotel está en el centro."),
            w("el tren", "потяг", "[tɾen]", "El tren sale a las ocho."),
            w("el mapa", "мапа", "[ˈmapa]", "Necesitamos un mapa de la ciudad."),
            w("las vacaciones", "канікули, відпустка", "[bakaˈθjones]", "En verano vamos de vacaciones."),
        )),
        LessonSpec("Робота і навчання", "Trabajo y estudios", "B1", listOf(
            w("la experiencia", "досвід", "[ekspeˈɾjenθja]", "Ella tiene mucha experiencia."),
            w("la entrevista", "співбесіда", "[entɾeˈβista]", "Mañana tengo una entrevista."),
            w("el compañero", "колега", "[kompaˈɲeɾo]", "Mi compañero me ayuda mucho."),
            w("el examen", "іспит", "[ekˈsamen]", "El examen es el lunes."),
            w("el sueldo", "зарплата", "[ˈsweldo]", "El sueldo es bueno."),
            w("el conocimiento", "знання", "[konoθiˈmjento]", "El conocimiento es poder."),
            w("la empresa", "компанія", "[emˈpɾesa]", "La empresa tiene cien empleados."),
            w("mejorar", "покращувати", "[mexoˈɾaɾ]", "Quiero mejorar mi español."),
        )),
    )

    private data class CourseSpec(val code: String, val title: String, val description: String, val lessons: List<LessonSpec>)

    private val courseSpecs = listOf(
        CourseSpec("en", "Англійська", "Базова лексика англійської мови від A1 до B1", english),
        CourseSpec("de", "Німецька", "Німецька мова від перших слів до B1", german),
        CourseSpec("es", "Іспанська", "Іспанська мова від перших слів до B1", spanish),
    )

    const val NATIVE_CODE = "uk"

    val courses: List<CourseDto> = courseSpecs.map {
        CourseDto(it.code, it.title, NATIVE_CODE, it.description, it.lessons.size)
    }

    val lessons: List<LessonDto> = courseSpecs.flatMapIndexed { ci, course ->
        course.lessons.mapIndexed { li, spec ->
            val lessonId = (ci + 1) * 100L + (li + 1)
            LessonDto(
                id = lessonId,
                courseCode = course.code,
                orderIndex = li + 1,
                title = spec.title,
                topic = spec.topic,
                level = spec.level,
                words = spec.words.mapIndexed { wi, a ->
                    WordDto(
                        id = lessonId * 100 + (wi + 1),
                        term = a[0], translation = a[1], transcription = a[2], example = a[3],
                        level = spec.level,
                    )
                },
            )
        }
    }

    fun lessonsFor(courseCode: String): List<LessonDto> = lessons.filter { it.courseCode == courseCode }
}
