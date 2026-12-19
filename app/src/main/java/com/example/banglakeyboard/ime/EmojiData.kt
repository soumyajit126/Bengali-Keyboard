package com.example.banglakeyboard.ime

data class EmojiCategory(
    val id: String,
    val icon: String,
    val title: String,
    val emojis: List<String>
)

object EmojiData {
    val CATEGORIES: List<EmojiCategory> = listOf(
        EmojiCategory(
            id = "smileys",
            icon = "😊",
            title = "Smileys",
            emojis = listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😉",
                "😊", "😇", "🥰", "😍", "🤩", "😘", "😋", "😛", "😜", "🤪",
                "🤗", "🤭", "🤫", "🤔", "🫡", "😐", "😑", "😶", "😏", "😌",
                "😔", "😪", "😴", "😷", "🤒", "🥵", "🥶", "🥳", "😎", "🤓",
                "😮", "😲", "🥺", "😢", "😭", "😤", "😠", "😡", "🤯", "😱"
            )
        ),
        EmojiCategory(
            id = "gestures",
            icon = "🙏",
            title = "Gestures",
            emojis = listOf(
                "🙏", "👋", "🤚", "🖐️", "✋", "👌", "🤏", "✌️", "🤞", "🫶",
                "🤟", "🤘", "🤙", "👍", "👎", "✊", "👊", "👏", "🙌", "🤝",
                "❤️", "🧡", "💛", "💚", "💙", "💜", "🤎", "🖤", "🤍", "💖",
                "💗", "💓", "💞", "💕", "💔", "❣️", "💯", "✨", "🔥", "🎉"
            )
        ),
        EmojiCategory(
            id = "food",
            icon = "☕",
            title = "Food & Chai",
            emojis = listOf(
                "☕", "🍵", "🥛", "🧃", "🍚", "🍛", "🍲", "🍜", "🥘", "🥟",
                "🍗", "🐟", "🍤", "🥚", "🍞", "🥖", "🥞", "🍰", "🧁", "🍩",
                "🍪", "🍫", "🍬", "🍮", "🍦", "🥭", "🍌", "🍎", "🍊", "🍇",
                "🍉", "🍓", "🥥", "🌶️", "🍋", "🥔"
            )
        ),
        EmojiCategory(
            id = "nature",
            icon = "🌸",
            title = "Nature",
            emojis = listOf(
                "🌸", "🌺", "🌹", "🌷", "🌼", "🌻", "🍀", "🌿", "🍃", "🌳",
                "☀️", "🌤️", "⛅", "🌧️", "⛈️", "🌈", "🌙", "⭐", "🌟", "💫",
                "🌊", "🔥", "❄️", "🦋", "🐦", "🕊️", "🐈", "🐕", "🐘", "🐯"
            )
        ),
        EmojiCategory(
            id = "objects",
            icon = "📱",
            title = "Daily",
            emojis = listOf(
                "📱", "💻", "⌨️", "🎙️", "🎧", "📷", "📚", "📖", "✏️", "📝",
                "📌", "📎", "🕒", "📅", "🏠", "🏫", "🏢", "🚗", "🚌", "🚆",
                "✈️", "⚽", "🏏", "🎵", "🎶", "🎬", "💡", "🔑", "🔒", "🛡️"
            )
        ),
        EmojiCategory(
            id = "symbols",
            icon = "✓",
            title = "Symbols",
            emojis = listOf(
                "✅", "❌", "⚠️", "❓", "❗", "⭐", "🔴", "🟠", "🟡", "🟢",
                "🔵", "🟣", "➡️", "⬅️", "⬆️", "⬇️", "🔄", "➕", "➖", "➗",
                "✖️", "♾️", "💬", "💭", "🇧🇩", "🇮🇳"
            )
        )
    )
}
