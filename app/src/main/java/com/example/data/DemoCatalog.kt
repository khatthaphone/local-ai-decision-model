package com.example.data

import com.google.mediapipe.tasks.decision.ChoiceQuestion
import com.google.mediapipe.tasks.decision.ScoreQuestion

data class EmojiOption(
    val emoji: String,
    val key: String,
    val description: String
)

data class SmartHomeActionOption(
    val key: String,
    val label: String,
    val description: String
)

data class ReviewSample(
    val id: Long,
    val text: String
)

object DemoCatalog {

    // Exactly 40 reply emojis (key = name, description = when to reply with it)
    val replyEmojis: List<EmojiOption> = listOf(
        EmojiOption("👍", "thumbs_up", "Reply to confirm, agree, acknowledge, or say sounds good"),
        EmojiOption("❤️", "red_heart", "Reply with love, warmth, deep appreciation, or affection"),
        EmojiOption("😂", "tears_of_joy", "Reply when the message is hilarious or makes you laugh out loud"),
        EmojiOption("🎉", "party_popper", "Reply to celebrate good news, a promotion, birthday, or big win"),
        EmojiOption("🙏", "folded_hands", "Reply to say thank you warmly, express gratitude, or wish luck"),
        EmojiOption("🔥", "fire", "Reply when something is awesome, impressive, exciting, or lit"),
        EmojiOption("😮", "open_mouth_surprise", "Reply when the message is shocking, surprising, or unexpected"),
        EmojiOption("😢", "crying_face", "Reply with sympathy when someone shares sad or heartbreaking news"),
        EmojiOption("😡", "angry_face", "Reply when reacting to something frustrating, unfair, or infuriating"),
        EmojiOption("🤔", "thinking_face", "Reply when pondering a question, unsure, or considering an idea"),
        EmojiOption("👏", "clapping_hands", "Reply to applaud an achievement, great job, or well-earned success"),
        EmojiOption("🥳", "partying_face", "Reply to celebrate a festive milestone, holiday, or party invite"),
        EmojiOption("😍", "heart_eyes", "Reply when something is adorable, gorgeous, or you absolutely love it"),
        EmojiOption("😅", "grinning_sweat", "Reply to a close call, awkward moment, or relieved nervous laugh"),
        EmojiOption("🙌", "raising_hands", "Reply to cheer, express excitement, or say finally we did it"),
        EmojiOption("💯", "hundred_points", "Reply when you completely agree or think something is 100% spot on"),
        EmojiOption("🤗", "hugging_face", "Reply to offer comfort, a warm virtual hug, or friendly support"),
        EmojiOption("😴", "sleeping_face", "Reply when someone says goodnight, is exhausted, or feeling sleepy"),
        EmojiOption("🤯", "exploding_head", "Reply when something is mind-blowing, unbelievable, or astonishing"),
        EmojiOption("😎", "sunglasses_cool", "Reply when something is smooth, confident, effortless, or cool"),
        EmojiOption("😢", "pleading_face", "Reply when something is deeply touching, sweet, or makes you say aww"),
        EmojiOption("🫡", "saluting_face", "Reply to confirm a task or duty with respectful 'on it, boss'"),
        EmojiOption("🤝", "handshake", "Reply to seal a deal, agree on a plan, or confirm collaboration"),
        EmojiOption("👀", "eyes", "Reply when curious, intrigued, or waiting eagerly for gossip or news"),
        EmojiOption("☕", "hot_coffee", "Reply to morning greetings, coffee plans, or needing caffeine"),
        EmojiOption("🍕", "pizza", "Reply when talking about dinner plans, food cravings, or eating out"),
        EmojiOption("🚗", "car", "Reply when someone says they are driving, commuting, or on the way"),
        EmojiOption("✈️", "airplane", "Reply when someone mentions a flight, vacation, or safe travels"),
        EmojiOption("🏃", "running", "Reply when rushing, running late, heading out, or working out"),
        EmojiOption("⏰", "alarm_clock", "Reply to reminders, schedules, deadlines, or waking up early"),
        EmojiOption("🌧️", "rain_cloud", "Reply when talking about rain, storms, or gloomy bad weather"),
        EmojiOption("☀️", "sun", "Reply to sunny weather, bright mornings, or cheerful outdoor plans"),
        EmojiOption("🤒", "sick_thermometer", "Reply when someone feels ill, caught a cold, or needs rest"),
        EmojiOption("💪", "flexed_biceps", "Reply to encourage someone, hype up effort, or say you got this"),
        EmojiOption("🤦", "facepalm", "Reply to a silly mistake, forgetfulness, or comical blunder"),
        EmojiOption("😬", "grimacing_face", "Reply to cringey, uncomfortable, or yikes bad-luck situations"),
        EmojiOption("🤞", "crossed_fingers", "Reply to wish good luck for an interview, exam, or hopeful outcome"),
        EmojiOption("🎂", "birthday_cake", "Reply specifically to wish someone a happy birthday"),
        EmojiOption("💐", "bouquet", "Reply to offer congratulations, heartfelt thanks, or thoughtful kindness"),
        EmojiOption("👋", "waving_hand", "Reply to say hello, welcome, or friendly goodbye")
    ).let { raw ->
        // Ensure distinct emoji symbol for pleading_face (🥺)
        raw.map { if (it.key == "pleading_face") it.copy(emoji = "🥺") else it }
    }

    val emojiByKey: Map<String, EmojiOption> = replyEmojis.associateBy { it.key }

    val emojiChoiceQuestion: ChoiceQuestion = ChoiceQuestion.withDescriptions(
        options = LinkedHashMap<String, String>().apply {
            replyEmojis.forEach { put(it.key, it.description) }
        },
        instructions = "Pick the best emoji reply for this received text message."
    )

    val sampleMessages: List<String> = listOf(
        "Just got the job offer!! Starting next Monday!",
        "Ugh I've been stuck in traffic for an hour and it's pouring rain",
        "Hey, want to grab coffee and catch up tomorrow morning?"
    )

    val defaultCameraOptions: List<String> = listOf(
        "Coffee",
        "Water bottle",
        "Laptop",
        "Phone",
        "Something else"
    )

    val smartHomeActions: List<SmartHomeActionOption> = listOf(
        SmartHomeActionOption(
            key = "light on",
            label = "Light On",
            description = "Turn on, switch on, brighten, or illuminate the room lights or lamp"
        ),
        SmartHomeActionOption(
            key = "light off",
            label = "Light Off",
            description = "Turn off, switch off, shut off, or darken the room lights or lamp"
        ),
        SmartHomeActionOption(
            key = "fan on",
            label = "Fan On",
            description = "Turn on or start the ceiling fan or room fan for airflow"
        ),
        SmartHomeActionOption(
            key = "fan off",
            label = "Fan Off",
            description = "Turn off or stop the ceiling fan or room fan"
        ),
        SmartHomeActionOption(
            key = "AC cooler",
            label = "AC Cooler",
            description = "Make the room cooler, lower the thermostat temperature, or turn AC down because it is hot"
        ),
        SmartHomeActionOption(
            key = "AC warmer",
            label = "AC Warmer",
            description = "Make the room warmer, raise the thermostat temperature, or heat up because it is cold"
        ),
        SmartHomeActionOption(
            key = "lock door",
            label = "Lock Door",
            description = "Lock or secure the front door so nobody can enter"
        ),
        SmartHomeActionOption(
            key = "unlock door",
            label = "Unlock Door",
            description = "Unlock or open the front door lock to let someone inside"
        ),
        SmartHomeActionOption(
            key = "none",
            label = "None / Unrelated",
            description = "Unrelated speech, greeting, gibberish, or not a smart home device command"
        )
    )

    val smartHomeQuestion: ChoiceQuestion = ChoiceQuestion.withDescriptions(
        options = LinkedHashMap<String, String>().apply {
            smartHomeActions.forEach { put(it.key, it.description) }
        },
        instructions = "Classify the spoken smart home command into one device action."
    )

    val reviewRubricLabels: List<String> = listOf(
        "Terrible",
        "Poor",
        "Okay",
        "Good",
        "Excellent"
    )

    val reviewScoreQuestion: ScoreQuestion = ScoreQuestion(
        rubric = listOf(
            "Terrible: extremely negative review describing a broken, unusable, or awful product or service",
            "Poor: mostly negative review with major complaints, defects, or disappointment",
            "Okay: mixed, neutral, or average review with both positives and negatives",
            "Good: positive review from a satisfied customer with minor drawbacks at most",
            "Excellent: enthusiastic, glowing 5-star review praising outstanding quality and recommending it"
        ),
        instructions = "Score this customer review on a 5-level quality rubric from terrible to excellent."
    )

    val defaultReviews: List<ReviewSample> = listOf(
        ReviewSample(
            id = 1L,
            text = "Arrived completely shattered, customer support never replied, and it stopped turning on after five minutes. Total waste of money."
        ),
        ReviewSample(
            id = 2L,
            text = "Battery drains way too fast and the plastic latch feels flimsy. Disappointed for the price I paid."
        ),
        ReviewSample(
            id = 3L,
            text = "It does the basic job fine, nothing special. Setup took longer than expected, though once running it's passable."
        ),
        ReviewSample(
            id = 4L,
            text = "Really solid build quality and intuitive controls. Packaging was a little scuffed, but I use it every day and like it a lot."
        ),
        ReviewSample(
            id = 5L,
            text = "Super fast delivery and works even better than advertised. Quiet, sleek, and genuinely makes my morning routine easier."
        ),
        ReviewSample(
            id = 6L,
            text = "Easily the best purchase I've made all year! Flawless craftsmanship, effortless setup, and worth every single penny. 10/10!"
        )
    )

    val defaultChecklistStatements: List<String> = listOf(
        "A person is visible",
        "This is indoors",
        "There is food",
        "There is readable text",
        "The photo is blurry"
    )
}
