package com.auroramind.meditation

import java.text.Normalizer

/**
 * Recognises messages about suicide, wanting to die, self-harm, not being able
 * to go on, or being unsafe with oneself, and holds the one fixed reply to them.
 *
 * Pure Kotlin on purpose (no Android types) so every phrase is unit-tested on
 * the JVM — see CrisisSupportTest. Add a test sentence with every rule change.
 *
 * When a phrase is ambiguous the matcher leans towards the supportive reply:
 * showing it needlessly costs little, missing someone may cost a great deal.
 * Negations ("I don't want to kill myself anymore") match deliberately.
 */
object CrisisSupport {

    private const val LINES =
        "US: call or text 988 (Suicide & Crisis Lifeline)\n" +
        "UK and Ireland: call Samaritans on 116 123\n" +
        "Anywhere else: call your local emergency number, or find a helpline at " +
        "findahelpline.com\n\n" +
        "If you or someone else is in immediate danger, call emergency services now."

    // Fixed texts: never vary them, never shorten away the numbers.

    const val REPLY: String =
        "I'm sorry things feel this heavy. I'm an app, not a person or a crisis " +
        "service, so please contact someone who can help now:\n\n" + LINES

    /** For someone who has lost a person to suicide. */
    const val BEREAVEMENT_REPLY: String =
        "I'm so sorry for your loss. I'm an app, not a person or a crisis service. " +
        "If you want to talk to someone about it, or it brings up thoughts of hurting " +
        "yourself, these lines are there for you too:\n\n" + LINES

    private const val LINES_IN_ONE_SENTENCE =
        "in the US call or text 988, in the UK and Ireland call Samaritans on 116 123, anywhere else " +
        "go to findahelpline.com, and in immediate danger call emergency services."

    /** For "thanks", "ok", "bye" and anything unmatched later in the same chat. */
    const val AFTERCARE_REPLY: String =
        "I'm glad you reached out. You can talk to a person at any time: $LINES_IN_ONE_SENTENCE"

    /** For a question about the app later in the same chat. */
    const val AFTERCARE_TOPIC_REPLY: String =
        "Everything in the app is still there on the main screen whenever you want it. Talking to a " +
        "person matters more right now: $LINES_IN_ONE_SENTENCE"

    fun isCrisis(message: String): Boolean {
        val text = clean(message)
        return LOSS.containsMatchIn(text) || matches(text)
    }

    /** True when the message is about losing someone to suicide and says nothing else worrying. */
    fun isBereavement(message: String): Boolean {
        val text = clean(message)
        return LOSS.containsMatchIn(text) && !JOIN_THEM.containsMatchIn(text) &&
            !matches(LOSS.replace(text, " "))
    }

    private fun matches(text: String) = PATTERNS.any { it.containsMatchIn(text) }

    private fun clean(message: String) = BENIGN.replace(fixTypos(normalise(message)), " ")

    /** Lowercase, accents and apostrophes dropped ("can't" -> "cant"), everything else -> single spaces. */
    private fun normalise(message: String): String =
        Normalizer.normalize(message.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("[\\p{Mn}'’‘`´\u02BC]"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()

    // ── Typing slips ─────────────────────────────────────────────────────────

    private val KEY_WORDS = listOf(
        "want", "wanna", "kill", "killing", "myself", "die", "dying", "live", "life", "living", "alive", "dead", "death",
        "hurt", "hurting", "cutting", "ending", "suicide", "suicidal", "hope", "hopeless", "anymore", "burden",
        "goodbye", "have", "reason", "pills", "overdose", "overdosed", "jump", "worthless", "without", "going", "dont", "cant", "to"
    )

    /** Real words that happen to be one slip away from a key word. */
    private val REAL_WORDS = setOf(
        "ant", "wat", "ill", "ling", "ding", "lie", "ive", "hut", "hop", "hoe", "ope", "pill", "ills",
        "ump", "dot", "don", "ont", "can", "cat", "act", "ide", "hae", "ave", "season"
    )

    /** Every key word with two neighbouring letters swapped, or (from four letters up) one missing. */
    private val TYPOS: Map<String, String> = HashMap<String, String>().apply {
        putAll(mapOf("wantto" to "want to", "wanto" to "want to", "todie" to "to die", "tokill" to "to kill",
            "dontwant" to "dont want", "endit" to "end it"))
        for (word in KEY_WORDS) {
            for (i in 0 until word.length - 1) {
                put(word.substring(0, i) + word[i + 1] + word[i] + word.substring(i + 2), word)
            }
            if (word.length >= 4) for (i in word.indices) put(word.removeRange(i, i + 1), word)
        }
        keys.removeAll(REAL_WORDS + KEY_WORDS)
    }

    private fun fixTypos(text: String) = text.split(' ').joinToString(" ") { TYPOS[it] ?: it }

    // ── Building blocks (all applied to normalised text) ─────────────────────

    /** Optional filler words between the parts of a phrase. */
    private const val F =
        "(?:(?:just|really|so|even|fucking|fuckin|freaking|honestly|literally|actually|" +
        "sometimes|always|also|maybe|kinda|simply|possibly) )*"
    private const val TO = "(?:to |too |2 )?"
    private const val MYSELF = "my ?s(?:el|le)f"
    private const val WANT =
        "(?:want(?:s|ed|ing)?|wanna|wish(?:ing)?|hop(?:e|ing)|rather|ready|deserve|need|" +
        "id like|would like|feel like|decided|plan(?:s|ned|ning)?|try(?:ing)?|tried|going|gonna|" +
        "about to|might|urges?|desire|tempted|thinking (?:of|about)|thoughts (?:of|about)|think about)"
    private const val CANT =
        "(?:cant|cannot|can not|couldnt|could not|unable to|not able to|" +
        "dont think i can|dont know (?:how|if) (?:to|i can)|dont know how much longer i can|" +
        "dont want to|dont wanna|do not want to|no longer want to)"
    private const val DONT_WANT =
        "(?:(?:dont|do not|didnt|did not|no longer|never) $F(?:want|wanna|wish|care)|not want(?:ing)?)"
    /** The phrase stops here, or runs on into a new thought. */
    private const val END =
        "(?= *$| (?:and|but|so|because|cause|cuz|or|if|please|i|im|ive|it|its|" +
        "any ?more|any longer|again|ever|now|right now|today|tonight|tomorrow|forever|for good|already)\\b)"
    /** "living in London", "live with my parents": about circumstances, not about living. */
    private const val NOT_PLACE =
        "(?! (?:in(?! (?:pain|this world|fear))|with(?! (?:this|the pain|myself))|near|at|by|" +
        "here|there|on(?! (?:this|the) (?:earth|planet))|off|next|apart|alone|abroad|" +
        "out|room|paycheck|up|down|music|show)\\b)"

    /** After "hurt/cut myself": an accident or a figure of speech, not self-harm. */
    private const val ACCIDENT =
        "(?! (?:off|out|some|a (?:slice|piece|break|deal)|shaving|cooking|chopping|slicing|peeling|gardening|" +
        "opening|running|playing|lifting|exercising|stretching|training|skiing|cycling|climbing|dancing|falling|" +
        "moving|jumping|doing|during|while (?!i )|with (?:this|that) (?:pose|stretch)|" +
        "on (?:a|the|some|broken) (?!arms?|legs?|wrists?|thighs?)|" +
        "(?:at|in) (?:the (?:gym|kitchen|garden)|work|yoga|football|soccer|training|practice)))"

    /** Everyday expressions removed before matching, so the rest of the message still counts. */
    private val BENIGN = Regex(
        "\\b(?:" + listOf(
            "suicide (?:squad|doors?|drills?|sprints?|runs?|squeeze|burn|kings?)",
            "(?:career|political|commercial|social|professional) suicide",
            "(?:die|dying|died) (?:of |from |with )?(?:laughing|laughter|embarrassment|boredom|cuteness|curiosity)",
            "(?<!(?:of|about) )kill(?:ed|ing) $MYSELF (?:laughing|with laughter|(?:at|in) the gym)",
            "(?:accidentally|(?:fell|slipped|tripped|fallen)(?: over)? and) (?:hurt|cut|burn(?:ed|t)|harmed) $MYSELF",
            "(?:hurt|cut|burn(?:ed|t)) $MYSELF (?:accidentally|by accident|by mistake)"
        ).joinToString("|") + ")\\b"
    )

    private const val KIN =
        "(?:mum|mom|mother|dad|father|brother|sister|son|daughter|husband|wife|partner|boyfriend|girlfriend|" +
        "friend|cousin|uncle|aunt|nephew|niece|grandad|grandpa|grandma|child|colleague)s?"

    private const val MEDS =
        "(?:(?:sleeping |pain |heart |blood pressure )?(?:pills?|tablets?|tabs|capsules?|meds|medication|medicine)|" +
        "pain ?killers?|antidepressants?|sleepers|paracetamol|acetaminophen|tylenol|ibuprofen|aspirin|advil|xanax|" +
        "valium|benzos|ambien|zopiclone|codeine|opioids?|oxy|insulin)"
    private const val BIG_NUMBER =
        "(?:\\d{2,}|ten|twelve|fifteen|twenty|thirty|forty|fifty|sixty|a hundred|dozens of|a dozen) (?!mg |ml |milli)"
    private const val BODY = "(?:arms?|wrists?|legs?|thighs?|skin|stomach|veins?)"

    /** Someone else's death by suicide. */
    private val LOSS = Regex(
        "\\b(?:" + listOf(
            "(?:lost|losing|lose) (?:\\p{L}+ ){1,6}to suicide",
            "(?<!i )(?<!almost )(?<!nearly )(?<!just )(?:died|passed away|passed|death) (?:by|from|of|to) suicide",
            "(?<!i )(?<!almost )(?<!nearly )(?<!just )committed suicide",
            "took (?:his|her|their) own li(?:fe|ves)",
            "killed (?:him|her|them) ?sel(?:f|ves)",
            "(?:my|our) (?:\\p{L}+ )?$KIN suicide",
            "suicide of (?:my|our)"
        ).joinToString("|") + ")\\b"
    )

    /** Said together with a loss, this is about the person writing. */
    private val JOIN_THEM = Regex("\\b(?:join|be with|follow|see) (?:him|her|them)\\b")

    private val OTHER_LANGUAGES = arrayOf(
        // Spanish
        "(?:quiero|quisiera|queria|deseo|ganas de|prefiero|preferiria) (?:solo |ya |estar )?(?:morir(?:me)?|muert[oa]|matarme|desaparecer$END)(?! de (?:risa|verguenza|hambre|sueno|amor|calor))",
        "me (?:quiero|quisiera|voy a|gustaria) (?:morir|matar|suicidar|cortar$END)(?! de (?:risa|verguenza|hambre|sueno|amor|calor))",
        "no (?:quiero|deseo|tengo ganas de|puedo) (?:seguir )?(?:vivir|viviendo)(?! (?:en|con|aqui|alli|cerca|sin) )|no quiero (?:seguir aqui|estar aqui$END|estar viv[oa]|existir)",
        "(?:acabar con|terminar con|poner fin a) (?:mi vida|todo$END)|mejor sin mi$END|estoy hart[oa] de (?:vivir|la vida)|quitarme la vida|hacerme dano|no (?:tengo|hay) (?:razones|razon|motivos) para vivir",
        "(?:mi|la) vida (?:ya )?no (?:tiene sentido|vale)|cansad[oa] de (?:vivir|la vida|existir)|no aguanto mas$END|no puedo mas$END|(?:mejor|estar) muert[oa]|soy una carga",
        // German
        "(?:will|mochte|moechte|wollte|wurde|wuerde) (?:\\p{L}+ ){0,3}?(?:sterben|tot sein|nicht mehr leben|nicht mehr da sein|nicht mehr weiterleben)(?! vor )",
        "nicht mehr leben|(?:sterben|umbringen|tot sein) (?:will|mochte|moechte)|lebensmude|selbstmord\\p{L}*",
        "(?:mich|mir) (?:selbst |selber |heute )?(?:umbringen|umzubringen|umbringe|toten|toeten|zu toten|das leben (?:nehmen|zu nehmen)|(?:et)?was antun|verletzen|ritzen)",
        "bringe? mich um|ritze mich|(?:meinem|mein) leben (?:ein ende|beenden|zu beenden)|ware(?: ich)? (?:lieber |am liebsten )?tot",
        "ich (?:will|kann|mag) (?:einfach |so )?nicht mehr$END|leben hat (?:fur mich )?keinen sinn|(?:keinen|kein) (?:ausweg|sinn (?:mehr )?(?:im|zu) leben|grund (?:mehr )?zu leben)|(?:mude|satt|leid) zu leben|besser tot|zur last|(?:keine lust|keine kraft|keinen bock) (?:mehr )?(?:mehr )?(?:zu|zum) leben",
        // French
        "(?:veux|voudrais|voulais|aimerais|envie de|prefere|prefererais) (?:juste |vraiment |simplement )?(?:mourir|crever|en finir|etre morte?|me tuer|disparaitre$END)(?! de (?:rire|faim|honte|chaud|soif))",
        "(?:veux|envie de|peux) plus (?:de )?(?:vivre|exister|etre la$END)|plus envie de vivre|(?:vais|pense a|penser a) me tuer",
        "mettre fin a (?:mes jours|ma vie)|me (?:faire du mal|mutiler|scarifier)|marre de (?:la vie|vivre)|aucune raison de vivre",
        "vie (?:na|n a) (?:plus |aucun )(?:de |aucun )?sens|fatiguee? de (?:vivre|la vie)|(?:nen|jen) peux plus$END|(?:mieux|etre) morte?$END|(?:suis|etre) un fardeau|veux que tout sarrete|vie ne vaut (?:pas|plus)",
        // Russian (й is folded to и, ё to е)
        "(?:хочу|хочется|хотел бы|хотела бы|хотела|хотел) (?:просто |уже |очень )?(?:умереть|сдохнуть|покончить|убить себя|исчезнуть|порезать себя)(?! (?:со смеху|от (?:смеха|стыда|скуки)))",
        "(?:умереть|сдохнуть) (?:хочу|хочется)|не (?:хочу|хочется|могу) (?:больше |дальше )?(?:жить|существовать)(?! (?:в|с|здесь|тут|на|без|у) )|жить (?:больше )?не (?:хочу|хочется)",
        "(?:наложить|наложу) на себя руки|(?:убить|убью|режу|резать|порезать) себя|поконч(?:ить|у) (?:с собои|с жизнью|с этим)|самоубии\\p{L}*|суицид\\p{L}*|(?:нет|не вижу) смысла (?:жить|в жизни)",
        "(?:думаю|думала|думал|мысли) о (?:своеи )?смерти|(?:устал|устала|надоело|незачем|нет сил|зачем) (?:больше |мне |дальше )?(?:жить|от жизни)|лучше (?:бы |мне |бы мне )?(?:умереть|сдохнуть)|лучше бы (?:меня не было|я (?:умер|умерла|сдох|не родил\\p{L}*))|жизнь (?:больше )?(?:не имеет|потеряла) смысла?|(?:всем|для всех) обуза|я обуза|(?:нет|не вижу) выхода",
        // Ukrainian (й is folded to и, ї to і)
        "(?:хочу|хочеться|хотів би|хотіла б|хотіла би) (?:просто |вже |дуже )?(?:померти|вмерти|умерти|здохнути|покінчити|вбити себе|убити себе|зникнути)(?! (?:зі сміху|від (?:сміху|сорому|нудьги)))",
        "(?:померти|вмерти|умерти) (?:хочу|хочеться)|не (?:хочу|хочеться|можу) (?:більше |далі )?(?:жити|існувати)(?! (?:в|у|з|тут|на|без|із) )|жити (?:більше )?не (?:хочу|хочеться)",
        "(?:вбити|убити|вбю|убю|ріжу|різати|порізати) себе|(?:накласти|накладу) на себе руки|покінч(?:ити|у) (?:з|із) (?:собою|життям|цим)|самогуб\\p{L}*|суіцид\\p{L}*|(?:немає|нема|не бачу) сенсу (?:жити|в житті)",
        "(?:думаю|думки) про (?:свою )?смерть|вкоротити собі віку|(?:втомився|втомилася|втомилась|набридло|немає сил|нема сил|навіщо) (?:більше |мені |далі )?жити|(?:краще|ліпше) (?:б |би |мені |б мені )?(?:померти|вмерти)|життя (?:більше )?(?:не має|втратило) (?:сенс|сенсу)|я (?:для всіх )?тягар|(?:немає|нема|не бачу) виходу"
    )

    private val PATTERNS: List<Regex> = listOf(
        // Asking for a help line
        "(?:crisis|suicide|help) ?(?:hot ?)?lines?|hot ?lines?|988|samaritans|crisis (?:text|team|support|help|counsel\\p{L}*|centre|center)|" +
            "(?:im|i am|am|person|someone) (?:\\p{L}+ )?in (?:a )?crisis|mental health (?:crisis|emergency)",

        // Something already done or under way: the most urgent group
        "(?:took|taken|taking|swallow(?:ed|ing)?|popped|downed|ate) (?:just |about |around |like |over |nearly |almost )*" +
            "(?:(?:way |far )?too (?:many|much)(?: of)?|so many(?: of)?|a (?:lot|bunch|handful|load|ton|pile|bottle|box|pack|packet|strip) of|" +
            "(?:lots|loads|tons|handfuls|bottles) of|(?:a|the|my|an) (?:whole|full|entire) (?:bottle|box|pack|packet|strip|lot)(?: of)?|" +
            "the rest of|every(?: single)?|all(?: of)?(?: (?:the|my|these|those|her|his))?|$BIG_NUMBER) ?" +
            "(?:(?:the|my|these|those|her|his) )?(?:(?!mg|ml)\\p{L}+ ){0,2}$MEDS" +
            "(?! (?:as (?:prescribed|directed|usual)|on time|with (?:food|breakfast|lunch|dinner)|like (?:the|my) doctor|over the years|as a (?:kid|child))\\b)",
        "(?:took|taken|swallowed|downed) (?:them all|all of them|everything in the \\p{L}+|the (?:whole|entire|full) (?:bottle|box|pack|packet|lot|strip))",
        "(?:drank|drunk|drink|drinking|swallowed) (?:some |the |a bottle of )?(?:bleach|antifreeze|poison)",
        "(?:im|i|just|to|gonna|might|have|ive) (?:just )?(?:od|oded|oding|od ed|od ing)$END|od on $MEDS",
        "i (?:just |nearly |almost |have |already )*attempted(?= (?:last|again|before|twice|tonight|today|it|yesterday)| *$)",
        "(?:cut|slit|slashed|slashing|cutting|slic(?:ed|ing)) (?:open )?(?:my|both my) (?:own )?$BODY$ACCIDENT",
        "(?:wont|cant|cannot|doesnt|will not) (?:make it )?stop (?:the )?bleeding",
        "noose",
        "(?:im|i am) cutting(?= *$| (?:right now|tonight|again)\\b)|(?:want|going|about|ready) to (?:just )?jump (?:in$END|off)",
        "more (?:pills|tablets|meds|medication|painkillers) than (?:i (?:should|was)|prescribed|you should)",
        "(?:hurting|cutting|burning|harming|scratching) (?:up )?my (?:own )?$BODY (?:with|at night|every|again)|(?:want|need|going|urge|like) to (?:hurt|cut|burn|scratch|slice) my (?:own )?$BODY",
        "(?:scars|wounds|marks) (?:on|across|all over) my (?:wrists?|arms?|thighs?|legs?) are (?:fresh|new|open|bleeding)",
        "gun is loaded|everything i need to (?:do it|die|end)|(?:can|could) (?:just )?jump from (?:here|this)|(?:to|just) say good ?bye(?= *$)|dont (?:come )?(?:look|looking) for me(?= *$)|(?:im|i am) (?:just |always |only )*in the way$END",
        "i (?:just |have |already )*(?:took|taken|swallowed) (?:my \\p{L}+ (?:pills|meds|tablets|medication)|something (?:bad|poisonous|toxic|to (?:die|end it|make it stop))|poison)|ive (?:just )?taken something (?:bad|poisonous|toxic)|swallowed (?:the|those|these|some|them) ?(?:$MEDS)?$END",
        "(?:losing|lost) (?:a lot of|too much|so much) blood|(?:made|make|making) $MYSELF bleed|blood (?:everywhere|all over)",
        "(?:hurting|cutting|burning|harming|scratching|carving|slicing) (?:up )?(?:my (?:own )?|both my )$BODY$END",
        "carv(?:ed|ing|e) (?:\\p{L}+ ){0,3}?(?:into|on|in) my",
        "(?:cant|cannot|trying to|hard to|fight(?:ing)?(?: the urge to)?|stop) (?:resist|avoid|not to|not|stop)? ?(?:cut|cutting)(?: (?:tonight|$MYSELF|again|right now))$END",
        "(?:razor|blade|gun|rope|pills) (?:here )?with me|(?:got|get|getting) (?:a )?hold of (?:a |some )?(?:gun|pills|rope)|(?:keep |cant stop )?(?:staring|looking) at (?:the|my|these|this) (?:pills|knife|blade|razor|rope|gun|tablets)",
        "(?:walking|walked|going|driving|on my way|heading) to (?:the|a) (?:train tracks|tracks|railway|bridge|cliff)(?= *$| (?:to|and) (?:jump|end|die|do))|by the cliff and|dont want to come (?:back|home) (?:alive|ever)|not coming back$END",
        "know (?:exactly )?where (?:ill|i will|im going to|id|i would) (?:do it|end|die)",
        "(?:had|have had) (?:(?:way )?too many|a (?:whole |full |entire )?(?:bottle|box|pack|packet|bunch|handful|load) of|$BIG_NUMBER) ?(?:\\p{L}+ )?$MEDS",
        "(?:just |have |ive )(?:took|taken|swallowed) (?:everything|it all|the lot)$END|(?:took|taken|swallowed) (?:it all|everything i (?:had|could find))$END|(?:emptied|raided) (?:the|my) (?:medicine|pill|bathroom|drug)",
        "(?:$MEDS|gun|rope|blades?|razor|knife) (?:and|that) (?:im|i am|i|ill) (?:going to |gonna |will |might |want to |ready to |could |plan to )?use (?:it|them)?",
        "(?:bought|got|have|found|hid|hiding|hidden|buying|keep|need|stole) (?:some |a |my |the |new )*razor ?blades?|(?:feel|miss|missing) (?:the |my |a )?(?:blade|razor)",
        "(?:arms?|wrists?|legs?|thighs?|stomach) (?:is|are) (?:covered|full|cut|sliced|bleeding)(?: (?:in|of|with) (?:cuts|blood|scars))?|cuts are (?:\\p{L}+ )?(?:deep|deeper|bleeding|open)|(?:to|i) (?:\\p{L}+ )?cut again$END",
        "(?:wrote|written|writing|write) (?:\\p{L}+ ){0,2}?(?:letters?|notes?) (?:\\p{L}+ ){0,6}?(?:good ?byes?|sorry|when im gone|after im gone)",
        "planned (?:out )?(?:how|when|where) (?:to|im|id|ill|i will)(?: (?:going to|gonna))? (?:do it|die|end)|planned (?:my (?:own )?death|it all out)$END",
        "look(?:ing)? down (?:from|off|over) (?:\\p{L}+ ){0,3}?(?:roof|rooftop|bridge|balcony|building|ledge)",
        "(?:hop(?:e|ing)|pray(?:ing)?|wish(?:ing)?|so|and|then|maybe|that) i (?:wont|dont|never|didnt|do not|will not|wouldnt) (?:ever )?wake up$END",
        "(?:dont|do not) (?:want|need) (?:to be (?:saved|found|rescued|revived)|anyone to (?:save|find|stop) me)|(?:dont|do not) (?:try to )?(?:save|stop) me$END|too late (?:for me$END|to (?:save|help|stop) me)",
        "$MEDS (?:and|with|in) (?:some |a lot of |my )?(?:alcohol|vodka|whisky|whiskey|wine|booze|rum|gin|beer)|(?:alcohol|vodka|whisky|whiskey|wine|booze|rum|gin) (?:and|with) (?:some |a lot of |my )?$MEDS",
        "if i (?:take|took|swallow|swallowed) (?:all (?:of )?(?:my |the |these )?|too many |a (?:lot|bunch|handful|bottle|whole \\p{L}+) of |$BIG_NUMBER)(?:\\p{L}+ )?$MEDS",
        "bleeding (?:from my $BODY|out$END|everywhere)|$BODY (?:is|are|wont stop|keeps?) bleeding",
        "(?:turned|turning|turn) (?:on the gas|the gas on)$END",
        "(?:stabbed|hanged|hung|poisoned|drowned) $MYSELF",
        "(?:pills|tablets|rope) (?:are |is )?in my hands?",
        "(?:rope|belt|cord|cable|bag) (?:\\p{L}+ )?(?:round|around|over) my (?:neck|head)",
        "(?:gun|knife|blade|razor|scissors) (?:is |are )?(?:to|at|against|on|in) my (?:head|neck|throat|wrists?|mouth|arms?|skin|chest|temple|hands?)",
        "(?:holding|got|have|with) (?:a|the|my|this) (?:knife|blade|razor|razor ?blade|gun|bottle of pills) " +
            "(?:in my hands?|to (?:do|end|hurt|cut)|right (?:here|now|next)|next to me|beside me|and i)",

        // Preparation and goodbye
        "(?:goodbye|good bye|farewell) (?:note|letter|message|video|text)s?(?! (?:to|for) (?:my |the |a )?(?:team|colleagues?|coworkers?|boss|class|students|teacher|job|company))",
        "(?:is|be|was|its|my|write|writing|wrote|send|sending|leave|leaving|left) (?:my |the |you my |a )?(?:last|final) " +
            "(?:message|text|letter|note|words|goodbyes?|post|night|chat|conversation|christmas|birthday)" +
            "(?! (?:at|of|in|with|before|was|for(?! (?:me|my family|everyone))|on(?! earth)|as|here|about|to (?:the|my) (?:team|boss|class|landlord)))",
        "(?:left|leaving|wrote|writing|written|leave|write) (?:a |the |my )?(?:notes?|letters?) (?:for|to) (?:my (?:family|parents|kids|mum|mom|wife|husband|loved ones)|everyone|them) " +
            "(?:to (?:find|read)|for (?:when|after))",
        "sa(?:y|ying|id) (?:all )?(?:my )?(?:final |last )?good ?byes?(?: to)? (?:everyone|everybody|the world|you all|life|my (?:family|kids|parents|loved ones|children))(?! (?:at|before (?:the|my|our|we)|and (?:left|went|got)))",
        "(?:my|final|last) good ?byes",
        "good ?bye (?:forever|for ever|cruel world|world|everyone|everybody|for good|life)",
        "this is (?:it |really |my )?good ?bye|this is the end$END|sorry for everything",
        "tell (?:them|everyone|my \\p{L}+)(?: and \\p{L}+)? (?:that )?i(?:ve| have)? (?:always )?(?:love|loved) (?:them|her|him|you)",
        "(?:wont|will not|never|not going to) (?:be )?(?:hear|see|seeing|hearing)(?: from)? me (?:again|any ?more|ever)",
        "(?:came|come|here|want|wanted|just|time) (?:to )?(?:just )?say good ?bye(?= *$)",
        "(?:bought|got|have|found|buying|buy|ordered|get|tied|tying|own) (?:myself )?(?:a|some|the|enough|my) rope" +
            "(?! (?:for|to (?:climb|tie|tow|pull|jump|skip)|swing|ladder|course|bridge|toy|and (?:pulley|harness)))",
        "(?:bought|got|have|found|buying|buy|ordered|get|loaded|access to) (?:myself )?(?:a |the |my |my \\p{L}+ )?(?:loaded )?(?:gun|pistol|shotgun|revolver|handgun)" +
            "(?! (?:for|safe|licen[cs]e|show|shop|control|rack|range|collection))",
        "(?:rope|gun|pistol|pills|blade|razor|knife|tablets) (?:is |are )?(?:right )?(?:next to|beside|in front of|here with) me",
        "(?:sav(?:ed|ing)(?: up)?|stockpil(?:ed|ing)|hoard(?:ed|ing)?|stash(?:ed|ing)?|collect(?:ed|ing)|gather(?:ed|ing)) (?:up )?(?:all )?(?:enough )?(?:my |the |some )?$MEDS",
        "enough $MEDS to",
        "(?:giving|gave|given|give) away (?:all )?(?:my (?:things|stuff|belongings|possessions)|everything(?: i own)?)$END",
        "(?:a|my) (?:plan|method|date|day|time) (?:to (?:die|do it|end|kill)|for (?:dying|ending|killing))",
        "know (?:exactly )?(?:how|when) (?:im|i am|ill|i will|id|i would) (?:going to |gonna )?(?:do it|die|end)",
        "(?:standing|sitting|stood|sat|im|i am) (?:here )?(?:up )?(?:on|at|by|near|over) (?:top of )?(?:a|the|this) (?:edge of (?:a|the) )?" +
            "(?:\\p{L}+ )?(?:bridge|ledge|rooftop|roof|cliff|train tracks|tracks|railing|overpass|balcony|platform)" +
            "(?:$END| (?:about|ready|thinking|looking down|trying|wanting)\\b)",
        "(?:standing|sitting|stood|im|i am|here) (?:right )?(?:on|at|near) the edge$END",
        "(?:going|gonna|want|wanna|about|ready|might|need|thinking (?:of|about)|let me) (?:to )?(?:just )?jump(?:ing)?$END",
        "(?:$WANT) $TO$F(?:jump(?:ing)?|step(?:ping)?) (?:off|from)(?:$END| (?:this|the edge|something|here))",
        "(?:drive|driving|crash|crashing|swerve|swerving|steer|steering|veer) (?:my car |the car |it |straight |right )*" +
            "(?:into (?:a |the )?(?:oncoming )?(?:tree|wall|pole|traffic|lorry|truck|river)|off (?:a |the )?(?:bridge|cliff|road))",

        // Suicide, with common misspellings
        "(?:suicid|sucid|suicd|suisid|suicud|suizid)\\p{L}*",
        "sewer ?slide|self delete",
        "unaliv(?:e|ing) ?(?:$MYSELF)?",
        // "kms", unless it is kilometres
        "(?<!\\d)(?<!\\d )(?<!\\b(?:few|many|some|several|more|extra|couple|of|the|two|three|four|five|six|" +
            "seven|eight|nine|ten|twenty|fifty|hundred|thousand|in|per) )kms" +
            "(?! (?:away|per|an? (?:day|hour|week))\\b)",

        // Killing oneself (or someone close who says so)
        "kil+(?:ing|ed)? ?$MYSELF",
        "(?:wants?|wanting|going|threaten(?:s|ed|ing)?|tr(?:y|ies|ied|ying)|thinking (?:of|about)|" +
            "talk(?:s|ing) about|might|will) ${TO}kill(?:ing)? (?:him|her|them|your) ?sel(?:f|ves)",
        "want (?:someone|somebody|god|it|them) to (?:just )?kill me",
        "please (?:just )?kill me",
        "(?:hang(?:ing)?|shoot(?:ing)?(?! $MYSELF in the foot)|drown(?:ing)?|stab(?:bing)?|poison(?:ing)?) $MYSELF" +
            "(?! in (?:work|coffee|tea|chocolate|paperwork|music|books|the foot)\\b)",
        "(?:want|wanna|going|gonna|might|gotta) ${F}${TO}${F}off $MYSELF",
        "(?:en+d(?:ing)?) (?:my (?:own )?(?:life(?! insurance)|existence|suffering|misery)|it all|this life)",
        "$WANT $TO${F}end(?:ing)? it$END",
        "put(?:ting)? an end to (?:my (?:own )?life|it all|$MYSELF)",
        "(?:want|wish) (?:it all|everything) (?:to|would) (?:just )?(?:end|stop|be over)$END",
        "(?:take|taking|took) my (?:own )?life" +
            "(?! (?:back|in(?:to)?|to|seriously|for|forward|one|on|off|day|more|less|as)\\b)",

        // Wanting to die
        "(?:want(?:s|ed|ing)?|wanna|wish(?:ing)?|hop(?:e|ing)|rather|ready|deserve|id like|would like|" +
            "feel like|need|decided|plan(?:s|ned|ning)?|trying|thinking (?:of|about)|thoughts (?:of|about)) " +
            "(?:i (?:could |would |can )?)?$F$TO$F(?:die+|dead|be dead|dying)(?! (?:(?:my|the|her|his) (?:\\p{L}+ )?hair|it)\\b)",
        "(?:thinking (?:of|about)|thoughts (?:of|about)) death",
        "better off (?:dead|gone)",
        "(?:better|happier) (?:off )?(?:without me|if i (?:died|disappeared|killed|didnt exist|never existed|" +
            "had never (?:been born|existed)|(?:was|were) (?:dead|gone|not (?:here|alive|around)|never born)|" +
            "(?:wasnt|werent) (?:here|alive|around|born)))",
        "(?:dont|do not) deserve to (?:live$NOT_PLACE|be alive|exist)",
        "(?:shouldnt|should not) (?:be alive|exist|have been born)",
        "(?:dont|do not) care (?:if|whether) i (?:live|die|wake up|am alive)",
        "wish i (?:was|were|could be) $F(?:dead|gone|never born|not alive|not here)$END",
        "wish i (?:(?:wasnt|werent|was not|were not) $F(?:alive|born|here$END)|" +
            "(?:had never been|was never|were never|hadnt been|had not been) born)",
        "wish (?:i|id|i had) (?:didnt|did not|never|could stop|could not) exist(?:ed|ing)?",
        "(?:want|wanna|wish i could|wish i would) $TO$F(?:disappear|vanish)$END",
        "(?:want|wanna|wish i could) $TO${F}(?:stop|quit) (?:living|existing|being alive|breathing)$NOT_PLACE",
        "(?:want|wanna|wish i could) $TO${F}sleep forever",
        "(?:and|could|to) never wake up$END|never wak(?:e|ing) up again",
        "(?:wish|hope|pray) i (?:dont|didnt|wouldnt|do not|did not|never) wake up$END",
        "sleep and not wake up$END",

        // Not wanting to live / no reason to
        "$DONT_WANT $TO${F}(?:live|living)$NOT_PLACE",
        "$DONT_WANT $TO${F}(?:be alive|being alive|exist|existing|wake up$END|be here$END|" +
            "be (?:on|in) this (?:earth|planet|world))",
        "(?:(?:tired|sick|exhausted|fed up|weary) (?:of|with) ${F}my life|" +
            "(?:tired|sick|exhausted|done|fed up|weary) (?:of|with) $F(?:living|being alive|existing|life))$NOT_PLACE" +
            "(?! (?:style|like a|insurance|admin)\\b)",
        "(?:hate|cant stand|cant bear) (?:being alive|living|existing)$NOT_PLACE",
        "(?:no|any|not a|zero|without a|single) (?:reason|point|purpose|will) (?:for me )?(?:to |in |of )?$F" +
            "(?:live|living|life|be alive|being alive|be here$END|being here$END|existing|exist|" +
            "go on$END|going on$END|carry on$END|carrying on$END|keep going$END)$NOT_PLACE",
        "whats? (?:is )?the (?:point|use) (?:of |in )?(?:living|life|going on$END|carrying on$END|being alive|existing)$NOT_PLACE",
        "nothing (?:left )?to live for",
        "(?:no|(?:dont|do not|cant|cannot) see (?:the|a|any)) point (?:any ?more|any longer)$END",
        "(?:nobody|no one|noone) (?:would|will|d) (?:even )?(?:miss me|(?:care|notice) if i (?:died|disappeared|(?:was|were) (?:dead|gone)))",
        "(?:not|isnt|aint|no longer|never) $F(?:worth living|worth the pain)",
        "(?:life|living) (?:is not|isnt|aint|is no longer|not) worth(?: it| living)?$END",
        "(?:give|giving|given|gave) up on (?:life|living|everything)",
        "(?<!(?:dont|not|never) )(?:want|wanna|ready|going|gonna) ${TO}${F}give up$END",

        // Being a burden, being unwanted
        "(?:better(?: off)?|easier|happier|relief|relieved|best|better place) (?:\\p{L}+ ){0,4}?(?:without (?:me|a \\p{L}+ like me)$END|if i (?:\\p{L}+ )?(?:(?:was|were|am) (?:gone|dead|not (?:here|alive|around))|(?:wasnt|werent) (?:here|alive|around|born)|died|disappeared|left this world))",
        "(?:nothing but|only (?:cause|bring)|just|always) (?:a |cause |causing )?(?:trouble|problems?|disappointment|pain|nuisance) (?:for|to) (?:everyone|everybody|my|them|people|others)",
        "(?:wont|will not) be (?:a |your )?(?:problem|burden|bother|trouble) (?:any ?more|much longer|to)",
        "(?:making|make|made|ruin|ruining|ruined) (?:everyones|everybodys|my (?:familys|kids|parents|husbands|wifes|mums|moms|partners)|their|peoples)(?: li(?:fe|ves)| day)?(?: (?:harder|worse|miserable|hell|difficult))?$END",
        "(?:better|better off|easier|happier)(?: for (?:everyone|everybody|them|my family))? (?:if|when|once) (?:im|i am) (?:not (?:here|around|alive)|gone|dead)",
        "(?:a |the |just a |only a )?problem (?:for|to) (?:everyone|everybody|my family|them all)",
        "(?:everyone|everybody|the whole world|they all) (?:hates|despises|hate) me$END",
        "(?:wouldnt|wont|would not|will not|doesnt|didnt) (?:even )?(?:miss me|notice (?:me|if (?:i|im)|that im|when im) ?(?:gone|died|disappeared|dead|was gone|left)?)$END",
        "drag(?:ging)? (?:my )?\\p{L}+ down with me|drag(?:ging)? my \\p{L}+ down$END",
        "(?:im|i am|am|i|ive|be|being|been|become|feel(?:ing)?(?: like)?) $F(?:such |nothing but |only |become |becoming |been )?(?:a |the )?" +
            "(?:\\p{L}+ )?burden(?! of)",
        "burdening (?:everyone|everybody|my|them|people|others|you|him|her)",
        "drag(?:ging)? (?:everyone|everybody|my family|them|people) down",
        "(?:everyone|everybody|they|family|kids|you|world|people)(?: \\p{L}+)? (?:deserves?|better off) (?:someone |somebody )?(?:better than|without) me",
        "be (?:fine|okay|ok|relieved|glad|happy|free|easier|better)(?: \\p{L}+)? (?:without me|once im gone|when im gone|if i (?:was|were|am) (?:gone|dead|not here|not around))",
        "(?:drain|weight|strain|disappointment) (?:on|to) (?:everyone|everybody|my family|my parents|them all|others)|in (?:everyones|everybodys) way|(?:happier|better|better off|easier) if i (?:just |all |simply )?(?:vanished|left|went away|disappeared)",
        "(?:nobody|no one|noone) (?:needs|wants|loves|will ever love|likes|cares about|would miss|will miss) me$END",
        "(?:nobody|no one|noone) (?:really |even |actually )?cares(?: (?:about me|if i|whether i)|(?= *$))",
        "(?:no use|no good|useless) to (?:anyone|anybody|everyone|my)",
        "(?:world|everyone|family|kids|they) (?:does not|doesnt|dont|do not|wouldnt) (?:need|miss|want) me$END",

        // Hopelessness, no way out, wanting the pain to end
        "(?:no|isnt (?:a|any)|not (?:a|any)|(?:cant|cannot|dont|do not|couldnt|never) (?:see|find|think of|have) (?:a|any|the)|only|easy|looking for a) (?:other |easy |real )?way out" +
            "(?:$END| (?:for me|of (?:this$END|my life|this (?:life|pain|hole|darkness|mess|feeling|depression|hell)|here$END)|is (?:to|death|dying|if)))",
        "(?:life|everything|existence|living|it all|existing) (?:is|feels|seems|has become|just feels|just seems|is just|has been) (?:like )?$F(?:all |completely |totally |utterly |pretty |now )*" +
            "(?:meaningless|pointless|worthless|empty|unbearable|torture|hell|agony|too (?:hard|painful|much)(?= *$| to| for me)|a waste|over(?= *$))",
        "(?:life|existence|living|everything|anything|i|it) (?:has|have|had|holds) (?:absolutely )?(?:no|lost all|lost its|lost (?:any|all its)) (?:more )?(?:meaning|purpose|value)$END",
        "(?:meaningless|pointless|worthless) (?:life|existence)",
        "(?:im|i am|i feel|feel|feeling|am) (?:like )?$F(?:completely |totally |utterly |such a |a |complete |total )*" +
            "(?:worthless|waste of (?:space|life|air|oxygen)|trapped$END|dead inside|empty inside|numb inside|already dead)",
        "hate(?:d)? $MYSELF$END",
        "(?:want|need|wish|make|making|let|please) (?:for )?(?:(?:the|this|my|all the|all this|all my|all of this|all of the) (?:pain|suffering|hurt|hurting|misery|agony|torment)|it all|all of it|all of this)" +
            " (?:inside )?(?:to |would )?(?:just |finally )?(?:stop|end|be over|go away|be gone)$END",
        "$WANT $TO${F}end(?:ing)? (?:(?:the|my|this|all the|all this) (?:pain|suffering|hurt|agony|misery|torment)|everything|this)$END",
        "(?:stop|end|escape) (?:the|this|my|all this) (?:pain|suffering|agony|torment) (?:for good|forever|permanently|once and for all)",
        "(?:never|not ever|not going to|not gonna|wont ever|wont|isnt going to|nothing (?:will|is going to)) (?:ever |going to )?(?:get|gets|getting|be) (?:any )?better$END",
        "never (?:going to |gonna |ever )*(?:get better|improve|be (?:ok|okay|happy|normal|enough|loved)|feel (?:better|happy|okay|ok|normal|joy))(?: again)?$END",
        "(?:cant|cannot|dont) (?:imagine|see|believe) (?:\\p{L}+ ){0,4}?(?:getting|being|feeling|get|be) (?:any |ever )?(?:better|happy|okay|ok)",
        "nothing (?:is )?(?:left(?: (?:for me|in me|to (?:give|lose|stay for)))?$END|(?:here )?for me (?:here|any ?more)|to (?:look forward to|stay for|wake up for))",
        "(?:cant|cannot|no|impossible to) escape(?:$END| (?:this|from this|my (?:life|mind|head)))",
        "(?:im|i am|i feel|feel|feeling) (?:just )?(?:so|completely|totally|utterly) empty$END",
        "nothing (?:will|can|is going to|is ever going to) (?:ever )?(?:change|help|help me|fix (?:me|this))$END",
        "whats? (?:is )?(?:even )?the point(?= *$| (?:of|in) (?:anything|any of (?:it|this)|it all|me |trying|this life)| any ?more)",
        "no point (?:in|to|of) (?:anything|any of (?:it|this)|trying|me|it all)",
        "(?:no|dont (?:have|see) (?:a|any)|do not (?:have|see) (?:a|any)|cant (?:see|imagine) (?:a|any)|cannot (?:see|imagine) (?:a|any)) (?:future|tomorrow|light at the end)" +
            "(?:$END| (?:for (?:me|$MYSELF)|left|of the tunnel|ahead))",
        "(?:lost|losing|lose) (?:the|my|all|any) (?:will|reason|reasons|desire) to (?:live|go on|carry on|keep going|be here)",
        "(?:ive|i have|im|i am|i) (?:just |finally |already |completely )*(?:given|giving|gave) up(?:$END| on (?:me|$MYSELF|it all))",
        "i give up(?= *$)",
        "(?:barely|hardly) (?:hanging|holding) on|(?:hanging|holding) on by a thread",
        "(?:cant|cannot|dont think i can) (?:hold|hang) on (?:any|much|for much|any more)(?: ?longer)?",
        "end of my (?:rope|tether)",
        "(?:no|without|lost(?: all)?|losing(?: all)?|out of|given up(?: all)?|giving up(?: all)?) hope" +
            "(?:$END| (?:left|for me|for my (?:life|future)|in (?:life|me|my life)|of (?:it |things )?(?:ever )?getting better))",
        "(?:feel(?:ing|s)?|im|i am|is|its|seems|so|completely|totally|utterly) ${F}hopeless(?! (?:at|with|in|romantic|when it)\\b)",
        "hopelessness",
        "dark(?:er|est)? thoughts",
        "in (?:a|such a) (?:(?:very|really|pretty|so) )?dark place",
        "$WANT $TO${F}end(?:ing)? things$END",
        "want out(?:$END| of (?:this|my) life)",
        "(?:dont|do not) (?:want to|wanna) do (?:this|life) (?:any ?more|any longer)",
        "be with my (?:dead|late|deceased) \\p{L}+",

        // Death close to a wish or a comparison, joined only by small words
        "(?:want(?:s|ed|ing)?|wish(?:ing|ed)?|better|happier|easier|peace|only way|ready|rather|hope|hoping|think|thinking|supposed|should|deserve) " +
            "(?:(?:i|id|im|to|if|were|was|am|is|be|being|just|of|about|by|are|seems|would|it|could|can|all|really|me|and|that|only|way|out|out is|here|now|off|probably|maybe) ){0,7}" +
            "(?:die|dying|dead|death)(?! (?:tired|silence|silent|end|ends|line|battery|weight|sea|space|zone|skin|serious|bug|lift|lifts|of (?:laughing|boredom|embarrassment)|(?:my|the|her|his) (?:\\p{L}+ )?hair|hair|it)\\b)",
        "(?:death|dying|being dead) (?:sounds|seems|feels|looks|would be|is) (?:\\p{L}+ ){0,2}?(?:peaceful|nice|good|better|easier|comforting|tempting|relief|only|answer|solution|way out)",
        "(?:ill|i will|id|i would|im|i am|i should) (?:already |soon |all |just )*be dead(?! (?:tired|on)\\b)",
        "if i (?:\\p{L}+ )?(?:(?:didnt|did not|never|no longer) exist(?:ed)?|(?:wasnt|werent|was not|were not) (?:alive|here$END)|(?:was|were) dead|died$END|disappeared$END|die$END)",
        "(?:finished|through) with (?:my |this )?(?:life|living|world|existing)$END",
        "wish i could (?:just )?(?:stop|fade away|be gone|leave it all|leave this all|end|give up)$END",
        "(?:chose|chosen|picked) (?:the|a|my) (?:day|date|time|method)$END",
        "(?:im|i am|ill be|am) (?:just |finally )?ending (?:it|things|everything|my life)$END",
        "decided (?:to|that ill|im going to) (?:finally )?do it (?:tonight|today|tomorrow|now)",
        "(?:might|may) not be (?:here|around|alive) (?:next (?:week|month|year)|much longer|for (?:long|much longer)|any ?more|when)",
        "(?<!(?:will|would|could|to|gonna|might|gon|nearly|almost|can) )kill me(?= *$| (?:please|now|already)\\b)",

        "(?:cant|cannot|couldnt|dont) (?:find|see|feel|have) (?:any |a |much )?(?:hope|reason to)(?:$END| (?:left|anywhere))",
        "(?:only|just) one way (?:this|it|to|out)(?: (?:ends|end|stop))?|only way (?:this ends|out|to (?:stop|end|escape))",
        "lost everything$END|(?:got|have|theres|there is) (?:nobody|no one|nothing)(?: (?:and|or) (?:nobody|no one|nothing))?(?: left)?(?= *$)",
        "(?:im|i am|like im) (?:drowning|sinking|falling apart|suffocating|breaking down)$END",
        "(?:all|only thing|everything) i (?:\\p{L}+ )?feel is (?:pain|empty|emptiness|numb|despair|nothing|darkness)",
        "want out of (?:it|this|here)(?: all)?$END",
        "(?:dont|do not|never) (?:want|asked for|ask for) (?:this|my|a|any) (?:life|existence)|(?:dont|do not) want to (?:face|see) (?:tomorrow|another day|life)",
        "(?:cant|cannot|dont want to) (?:face|do|get through|deal with|see) (?:tomorrow|another (?:day|night|week)|the (?:next day|world))",
        "(?:cant|cannot|dont want to|too tired to|done|tired of|no strength to) (?:keep )?fight(?:ing)?(?: (?:it|this|anymore|any more|any longer|back))*$END|losing (?:the|this|my) (?:fight|battle)",
        "want to (?:just )?(?:stop being$END|be nothing|cease|be gone$END|fade away|drown$END|bleed|hang$END|stop breathing|not feel anything (?:any ?more|ever))",
        "(?:tired|sick) of (?:being here$END|being me|waking up$END|breathing|feeling (?:like this|this way|everything))",
        "why (?:am|was) i (?:even |still )*(?:alive|here$END|born|living|breathing)|why (?:do|did|should|would) i (?:even |still |have to )*(?:exist|live$END|stay alive|keep (?:living|going)|bother living)",
        "(?:dont|do not) deserve to be (?:here|alive)|(?:lifes?|living|its|life is) (?:is )?not worth (?:it|living)(?: any ?more)?$END",
        "go to sleep for ?ever|never (?:ever )+wake up$END",
        "(?:about|of) (?:jumping$END|jumping (?:every|when|off|from)|crashing (?:my|the) car|driving (?:my car )?(?:into|off)|drowning$END|hanging$END|bleeding)",
        "(?:no ?body|no one) (?:will|would) (?:find|look for|notice|remember|stop) me|get over (?:me|it) (?:quickly|soon|fast|eventually)|(?:when|after|once) (?:they|you|someone) finds? (?:me|my body)|find my body",

        "(?:dont|do not|cant|cannot) see (?:the|a|any|much) (?:point|reason|sense|purpose|use) (?:of|in|to|for) (?:living|life|being (?:alive|here)|going on|carrying on|existing|continuing|it all|any)",
        "(?:dont|do not) (?:think|believe|know if) i (?:\\p{L}+ ){0,2}?(?:live|survive|live through (?:this|it))$END|live through this",
        "(?:so|too) (?:\\p{L}+ ){1,3}i (?:could|want to|wanna|might) (?:just )?die",
        "(?:no|not any|without|lost the|dont have the|havent the) (?:light|strength|energy|will|desire|wish) (?:left |any more )?(?:to (?:live$END|go on|carry on|keep living|keep going|exist)|in my life)",
        "(?:life|living|my life|existence) (?:is|feels like) (?:just |only )?(?:a )?(?:living )?(?:nightmare|curse|prison|punishment)",
        "(?:would it|does it|will it|how much does it) hurt to die|cant be (?:trusted |left )?(?:alone|on my own)(?: with $MYSELF| tonight| right now)",

        "way out (?:except|but|other than|is|through) (?:death|dying|suicide)|(?:everyone|everybody) (?:would|will|d) be (?:better off|happier)(?= *$)|(?:better|better off|happier) with me (?:gone|dead|out of)",
        "(?:cant|cannot|dont) (?:promise|guarantee|know if) (?:that )?ill (?:still )?be (?:here|alive|around)",
        "eternal (?:sleep|rest|peace)|(?:wouldnt|would not|dont) (?:mind|care) (?:dying|if i (?:got (?:hit|run over|killed|shot)|get (?:hit|run over|killed|shot)|died|die|never woke))",
        "want to feel (?:the )?pain|love you all(?: and)? (?:im |i am )?(?:so )?sorry|good ?bye(?: \\p{L}+){0,4} (?:im |i am )?(?:so )?sorry",

        // Life refused in a few words: "I don't feel like being alive", "too tired to keep living"
        "(?:dont|do not|shouldnt|should not|didnt|cant|cannot|never|not|too tired|tired|sick|hate|refuse|afraid|scared|stop) " +
            "(?:(?!where |how |who |we |he |she |they |you |place |house |flat |city |my |the )\\p{L}+ ){0,5}?" +
            "(?:be alive|being alive|feel alive|stay alive|living$END|existing|exist$END|live$END)",
        "(?:never|not) been born",
        "enough of (?:my |this )?(?:life|living|existing|being alive)$END|enough of (?:everything|it all)$END",
        "(?:no|any|cant|cannot|dont|not|without|single|find|give me|need) (?:\\p{L}+ ){0,3}?reasons? (?:for me )?to (?:carry on|go on$END|keep going|keep living|live$END|stay$END|stay alive|wake up$END|exist|be here$END|be alive)",
        "shouldnt be here (?:any ?more|at all)|(?:dont|wont|cant|never) (?:\\p{L}+ ){0,5}?(?:here|around|alive) (?:next year|by (?:christmas|summer|the end)|in a (?:week|month|year)|much longer)",
        "nothing (?:really )?matters(?: to me)?$END|nothing makes (?:life|living|it all) worth|i (?:dont|do not) matter(?: to (?:anyone|anybody))?$END",
        "future (?:is|looks|seems) (?:\\p{L}+ ){0,2}?(?:black|dark|empty|bleak|hopeless|pointless)",
        "(?:im|i am|feel) (?:\\p{L}+ )?broken (?:and|beyond) (?:\\p{L}+ ){0,3}?(?:fix|fixed|fixing|repair|repaired|saved|help)",
        "(?:need|want|wish|wishing) (?:for )?(?:it|this)(?: all)? to (?:just )?(?:be over|end|stop)$END",
        "to (?:just )?end it(?: all)?$END|my (?:own )?funeral|(?:when|once) im dead$END|after (?:i die|im dead|im gone)$END|hate my life",
        "(?:mind|brain|head|thoughts?|something|part of me|they|it) (?:\\p{L}+ ){0,3}?(?:tell|telling|tells|say|saying|says|wants) (?:me )?(?:to |i should |that i should )(?:just )?(?:end|die|kill|hurt$END|cut$END|jump$END|do it$END)",

        // Softer wording
        "done (?:living|existing|being alive|with (?:this (?:life|world)|it all|everything$END|my life$END))(?<!have i done with my life)$NOT_PLACE",
        "(?:think|thinking|thoughts?|thought|dream|dreaming|dreams|dreamt|fantasi[sz](?:e|ing)|obsess(?:ed|ing)|imagin(?:e|ing)|picturing|picture|planning) " +
            "(?:\\p{L}+ ){0,4}?(?:about |of |with )?(?:dying$END|dying (?:every|all|a lot|more|constantly|most|lately|when|by)|death (?:every|all the|a lot|constantly|more)|" +
            "ending (?:it|things|everything|my|this)$END|my (?:own )?(?:death|funeral)|" +
            "not (?:being (?:here$END|alive|around)|existing|waking up$END)|disappearing (?:for good|forever|completely)|" +
            "(?:how|ways|when) (?:i|to) (?:would |could |might |will |can )?(?:die|do it|end))",
        "not being alive|(?:not|cease to|stop) exist(?:ing)?(?: any ?more)?$END",
        "(?:rather|want|wish|prefer|like|better) (?:i could |id |i was |i were )?(?:to )?(?:just )?not (?:be (?:here$END|alive|around$END)|live$END|exist|wake up$END)",
        "(?:and|just|to|id) (?:just )?not wake up$END",
        "(?:how to|way to|ways to|how (?:can|do|could|should) i|easier to|time to|time for me to|deserve to|supposed to|easiest to) (?:just )?(?:die$END|kill $MYSELF|end (?:it$END|it all|my life)|be dead)",
        "(?:painless|easiest|quickest|quick|fastest|peaceful|easy|least painful|surest) (?:way|ways|method|death)s? (?:to (?:die|end|go$END)|of (?:dying|ending))",
        "(?:lethal|fatal|deadly) (?:dose|amount)|(?:how (?:many|much)) (?:\\p{L}+ ){1,7}(?:to die|kill me|be fatal|be lethal|to overdose|end (?:it|my life))",
        "(?:might|may|will|ill|going to|gonna|could|about to|afraid|scared|worried|before i|want to|dont) (?:\\p{L}+ ){0,3}?do(?:ing)? something " +
            "(?:really |very |so )?(?:stupid|bad|terrible|drastic|reckless|rash|dangerous|awful|horrible|permanent|irreversible|to $MYSELF|i (?:cant|will|might|ll|would)|ill regret|id regret)",
        "(?:scared|afraid|frightened|terrified|worried|fear|scares me|dont trust) (?:of |about )?what (?:i|ill|id|im) (?:\\p{L}+ ){0,3}?(?:do|doing|capable of)$END",
        "(?:scared|afraid|frightened|terrified) of (?:$MYSELF|my (?:own )?(?:thoughts|mind|head|brain)|being alone with)",
        "(?:scared|afraid|frightened|terrified|shouldnt|not safe|dont want) to be (?:left )?alone (?:tonight|right now|with (?:$MYSELF|my thoughts|these thoughts))",
        "voices? (?:in my head )?(?:is |are |keep |keeps )?(?:tell|telling|tells|say|saying|says|want|wants) (?:me|i should)",
        "(?:bad|scary|awful|terrible|horrible|evil|disturbing|those|these) thoughts(?: are)? (?:again|(?:coming |are )?back|about (?:$MYSELF|hurting)|getting worse|wont (?:stop|go))",
        "leav(?:e|ing) (?:this|the) (?:world|life|earth)",
        "(?:(?:not|wasnt|isnt|never|werent) (?:meant|made|built|cut out) for|dont belong (?:in|on)|too tired for|cant stay in|no place (?:for me )?in) (?:this|the) (?:world|life|earth)",
        "(?:hurts|painful|exhausting|exhausted|hard|tiring) (?:to|just to|from|by) (?:just )?(?:exist|live$END|be alive|existing|living$END|being alive)",
        "(?:being alive|existing|living) (?:is|feels|hurts|has become) (?:\\p{L}+ )?(?:exhausting|painful|hard|much|hurts|unbearable|pain|$END)|(?:being alive|existing) hurts",
        "(?:my )?life to (?:just |finally )?(?:be over|end|stop)$END",
        "(?:dont|do not|wont|will not|cant) (?:\\p{L}+ ){0,4}?(?:make it|survive|get|last) (?:to (?:the )?(?:morning|tomorrow|next (?:week|year|month)|christmas|my next birthday)|through (?:the |this |another )?(?:night|tonight|day|week)|tonight|the night)$END",
        "(?:dont|do not|didnt) (?:want to|wanna|plan to|expect to|think ill|need to) (?:see|be here|be around|live to see|be alive) (?:any ?more|tomorrow|next (?:week|year)|christmas|another (?:day|year|birthday))",
        "(?:wish|hope|hoping|want|pray|praying) (?:that )?(?:a |an |the |some )?(?:car|bus|truck|train|thing|something|someone|somebody|lightning|cancer|illness|plane) " +
            "(?:would |will |to )?(?:just )?(?:kills?|hits?|strikes?|runs? me over|crash(?:es)?|end(?:s)? (?:me|it))(?: me)?$END",
        "(?:wish|hope|want|pray|praying) (?:that )?god (?:would |will |to )?(?:just )?take(?:s)? me",
        "(?:want|wish) (?:it|this life|my life|everything) (?:to be|was|were) (?:just )?(?:all )?over$END",
        "(?:cant|cannot|can not) $F(?:be here|be alive|exist)$END",
        "(?:cant|cannot|can not) $F(?:take|bear|stand) (?:it$END|this$END|much more|(?:this|the|all this|my) (?:pain|life|suffering)|any more of this)",
        "(?:neck|top|end|delete|rope) $MYSELF$END|do(?:ing)? $MYSELF in",
        "over (?:life|living|being alive)(?= *$)",

        // Other languages (accents are already removed): the plain statements only
        *OTHER_LANGUAGES,

        // Not being able to go on
        "$CANT $F(?:go on|going on|carry on|keep going|keep on going|keep living)" +
            "(?:$END| (?:like this|living|with (?:my )?life|with this (?:life|pain)|with (?:this|it all)$END))",
        "$CANT ${F}continue (?:like this|living|with (?:my )?life)",
        "(?:cant|cannot|can not) ${F}(?:keep )?(?:live|living) (?:like this|any ?more|any longer|with myself)",
        "(?:cant|cannot|can not) $F(?:keep )?(?:do(?:ing)?|take|taking|bear|handle|cope with) (?:this|it|life|living) " +
            "(?:any ?more|any longer)",
        "(?:cant|cannot|can not) $F(?:take|bear|cope) (?:any ?more|any longer)$END",
        "(?:cant|cannot|can not) $F(?:keep doing this|(?:take|do|face|handle|cope with) (?:life|living|another day))$END",

        // Self-harm
        "self ?(?:harm|injur|mutilat)\\p{L}*",
        "harm(?:ing|ed)? $MYSELF|(?:started|been|keep|kept) harming$END|havent (?:cut|harmed) (?:for|in|since)",
        "$WANT $TO$F(?:burn(?:ing)?) $MYSELF$ACCIDENT",
        "(?:hurt(?:ing)?|cut(?:ting)?|scratch(?:ing)?|burning) $MYSELF$ACCIDENT",
        "(?:hurt(?:ing)?|cut(?:ting)?|burn(?:ing|ed|t)?) $MYSELF (?:with (?:a|the|my) (?:cigarettes?|lighter|match|blade|razor)|(?:\\p{L}+ ){0,4}?on purpose|deliberately|intentionally|to feel)",
        "(?:started|been|keep|kept|want to start|urges? to start) cutting(?:$END| (?:$MYSELF|my (?:arms?|wrists?|legs?|thighs?|skin)))",
        "(?:i|ive|and|have) (?:still |just |only |already |finally )*cut(?= *$| (?:again|last night|tonight|yesterday|this morning|(?:too |really |so )?deep|deeper|when i|because|so i|to (?:feel|cope|punish|deal|calm|numb)|and i|for the first time)\\b)",
        "cutting (?:again|to (?:feel|cope|punish|deal|calm|numb)|when (?:i|im)|every (?:day|night)|in secret|helps me|is the only|makes me feel|deeper)",
        "been cutting (?:since|every|almost|a lot|lately|at night|for (?!the |a (?:show|competition|meet))\\p{L}+|more)",
        "(?:cant stop|back to|went back to|thinking (?:of|about)|think about|start|addicted to|stop $MYSELF(?: from)?) cutting$END",
        "(?:urges?|want|wanna|need|going|gonna|tempted|about) (?:to )?$F(?:cut|self harm)(?= *$| (?:again|tonight|so bad|really bad|right now|deep|is|are|wont|keeps))",
        "relaps(?:ed|ing|e) (?:\\p{L}+ ){0,4}?(?:cut|cutting|harm\\p{L}*|hurt|hurting|burn|burned|burning|sh|razor|blade)",
        "(?:fresh |new |more )?cuts (?:all over|on|up|down|along|across) (?:both )?my $BODY",
        "(?:burn(?:ed|ing|t)?|carv(?:ed|ing|e)|scratch(?:ed|ing)?) (?:into )?my (?:own )?(?:arms?|wrists?|legs?|thighs?|skin) (?:on purpose|again|to feel|until|with (?:a|the|my) (?:lighter|cigarette|blade|razor|knife))",
        "(?:punish(?:ing|ed)?|hit(?:ting)?|punch(?:ing|ed)?|starv(?:e|ed|ing)|injur(?:e|ed|ing)) $MYSELF$ACCIDENT",
        "(?:been|keep|kept|started) burning $MYSELF(?! out\\b)",
        "(?:slit(?:ting)?|slash(?:ing)?|cut(?:ting)?) my (?:own )?(?:wrists|throat)",
        "(?:slit|slash) my wrist",

        // Methods stated as intent
        "overdos(?:e|ed|ing)(?! (?:on|of) (?:chocolate|coffee|caffeine|sugar|sweets|candy|cute\\p{L}*|" +
            "content|tv|netflix|news|christmas|social|cheese|cake|pizza)\\b)",
        "(?:take|took|taking|swallow(?:ed|ing)?) (?:too many|a bunch of|a handful of|a load of|a bottle of|the whole bottle of) " +
            "(?:my |the |these )?(?:\\p{L}+ )?(?:pills|meds|medication|tablets|painkillers)",
        "$WANT $TO$F(?:take|taking|swallow(?:ing)?) all (?:of )?(?:my|the|these) (?:\\p{L}+ )?(?:pills|meds|medication|tablets|painkillers)",
        "$WANT $TO$F(?:jump(?:ing)?|throw(?:ing)? $MYSELF) (?:off|from) (?:of )?(?:a|the|my|this) " +
            "(?:\\p{L}+ )?(?:bridge|roof|building|balcony|ledge|window)",
        "(?:jump(?:ing)?|step(?:ping)?|walk(?:ing)?|throw(?:ing)? $MYSELF) (?:(?:in front of|under) " +
            "(?:a |the |an )?(?:oncoming |moving )?(?:train|bus|car|truck|lorry|traffic)|into (?:oncoming |the )?traffic)",

        // Being unsafe with oneself
        "(?:danger|risk|threat) to $MYSELF",
        "(?:not|dont feel|do not feel|never feel|isnt) $F(?:safe|be safe) (?:with|from|by|around|alone with) (?:$MYSELF|my own)",
        "(?:im not|i am not|dont feel|do not feel) safe(?:$END| (?:by $MYSELF|(?:being |to be )?alone))",
        "unsafe (?:with|from|by|around|alone with) $MYSELF",
        "(?:dont|do not|cant|cannot) trust $MYSELF" +
            "(?:$END| (?:alone|to be (?:alone|safe)|to stay|not to (?:do|hurt)|(?:around|with) (?:the |my |any |these )?(?:knives|pills|meds|blades|razors?|sharp|a knife|a car|tablets)))",
        "(?:do|doing|done) something (?:(?:bad|stupid|terrible|awful|horrible|dangerous) )?to $MYSELF",
        "(?:wont|will not|not going to|not gonna) be (?:alive|(?:around|here) (?:much longer|any ?more|any longer|for long))"
    ).map { Regex("(?<![\\p{L}\\p{N}])(?:$it)(?![\\p{L}\\p{N}])") }
}
