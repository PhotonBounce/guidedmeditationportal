package com.auroramind.meditation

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

    /** For "thanks", "ok", "bye" and the like soon after one of the replies above. */
    const val AFTERCARE_REPLY: String =
        "I'm glad you reached out. You can still talk to a person at any time: in the US call or " +
        "text 988, in the UK and Ireland call Samaritans on 116 123, anywhere else go to " +
        "findahelpline.com, and in immediate danger call emergency services."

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

    private fun clean(message: String) = BENIGN.replace(normalise(message), " ")

    /** Lowercase, apostrophes dropped ("can't" -> "cant"), everything else -> single spaces. */
    private fun normalise(message: String): String = message.lowercase()
        .replace(Regex("['’‘`´]"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()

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
        "urges?|desire|tempted|thinking (?:of|about)|thoughts (?:of|about)|think about)"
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

    private val PATTERNS: List<Regex> = listOf(
        // Suicide, with common misspellings
        "(?:suicid|sucid|suicd|suisid|suicud)\\p{L}*",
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
        "wish i (?:didnt|did not|never|could stop|could not) exist(?:ed|ing)?",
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

        // Hopelessness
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
        "harm(?:ing|ed)? $MYSELF",
        "$WANT $TO$F(?:burn(?:ing)?) $MYSELF$ACCIDENT",
        "(?:hurt(?:ing)?|cut(?:ting)?) $MYSELF$ACCIDENT",
        "(?:hurt(?:ing)?|cut(?:ting)?|burn(?:ing|ed|t)?) $MYSELF (?:on purpose|deliberately|intentionally|to feel)",
        "(?:started|been|keep|kept|want to start|urges? to start) cutting(?:$END| (?:$MYSELF|my (?:arms?|wrists?|legs?|thighs?|skin)))",
        "i (?:still )?cut(?= *$)",
        "(?:urges?|want|need) to cut(?= *$)",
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
            "(?:$END| (?:alone|to be (?:alone|safe)|to stay|not to (?:do|hurt)|around (?:knives|pills)))",
        "(?:do|doing|done) something (?:(?:bad|stupid|terrible|awful|horrible|dangerous) )?to $MYSELF",
        "(?:wont|will not|not going to|not gonna) be (?:alive|(?:around|here) (?:much longer|any ?more|any longer|for long))"
    ).map { Regex("\\b(?:$it)(?![\\p{L}\\p{N}])") }
}
