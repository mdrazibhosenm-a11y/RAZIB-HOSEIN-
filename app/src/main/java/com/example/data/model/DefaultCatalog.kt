package com.example.data.model

data class VirtualGift(
    val id: String,
    val name: String,
    val emoji: String,
    val coinCost: Long
)

data class CoinPackage(
    val id: String,
    val coins: Long,
    val priceLabel: String,
    val bonusLabel: String
)

object DefaultCatalog {

    val virtualGifts = listOf(
        VirtualGift("gift_rose", "Neon Rose", "🌹", 15L),
        VirtualGift("gift_fire", "Nitro Boost", "🔥", 30L),
        VirtualGift("gift_crown", "Royal Crown", "👑", 100L),
        VirtualGift("gift_car", "Cyber Supercar", "🏎️", 250L),
        VirtualGift("gift_dragon", "Cosmic Phoenix", "🐉", 500L),
        VirtualGift("gift_diamond", "Diamond Trophy", "💎", 1000L)
    )

    val coinPackages = listOf(
        CoinPackage("pack_100", 100L, "$0.99", "+10% Bonus"),
        CoinPackage("pack_500", 550L, "$4.99", "Popular"),
        CoinPackage("pack_1200", 1200L, "$9.99", "Best Value"),
        CoinPackage("pack_3500", 3500L, "$24.99", "VIP Bundle")
    )

    val defaultEmojiPacks = listOf(
        EmojiPack(
            id = "pack_gaming_hype",
            name = "Gaming Hype",
            emojis = listOf("🎮", "🔥", "🏆", "👑", "⚡", "💥", "🎯", "🚀"),
            premium = false,
            coinPrice = 0L,
            enabled = true
        ),
        EmojiPack(
            id = "pack_royal_vip",
            name = "Royal Victory",
            emojis = listOf("💎", "🦁", "🛡️", "⚔️", "🏅", "🌟", "🎉", "🥂"),
            premium = true,
            coinPrice = 50L,
            enabled = true
        )
    )

    // 25 Rich Categories / Games for RAZIB PLACE Gaming Hub
    val games25: List<GameItem> = listOf(
        GameItem("game_ludo_king", "Ludo Royal Arena", "Board", "Classic 4-token dice race with cosmic power squares.", "🎲", "#FFB800", "LUDO", 10L, 60L, 1840L, true, true),
        GameItem("game_turbo_racers", "Neon Car Racing", "Racing", "Dodge incoming cyber traffic across 3 high-speed lanes.", "🏎️", "#00E5FF", "CAR_RACING", 15L, 80L, 2190L, true, true),
        GameItem("game_ff_drop", "FireZone Battle Royale", "Battle Royale", "Free-Fire style survival drop — dodge zone strikes & collect loot!", "🔥", "#FF2D95", "BATTLE_ROYALE", 20L, 120L, 3420L, true, true),
        GameItem("game_tic_tac", "Cyber Tic-Tac-Toe", "Puzzle", "Fast tactical 3x3 duel against the arena AI.", "⭕", "#10E58B", "TIC_TAC_TOE", 5L, 30L, 640L, true, false),
        GameItem("game_lucky_dice", "Lucky Dice Clash", "Casino & Dice", "Roll double neon dice to beat the house target.", "🎯", "#FFB800", "LUCKY_DICE", 10L, 50L, 920L, true, false),
        GameItem("game_reflex_tap", "Lightning Reflex Tap", "Arcade", "Tap glowing targets within milliseconds before energy drains.", "⚡", "#00E5FF", "COLOR_TAP", 10L, 55L, 1110L, true, false),
        GameItem("game_trivia_world", "Global Trivia Royale", "Trivia", "Test world gaming, sports, and science knowledge.", "🧠", "#A855F7", "TRIVIA", 10L, 65L, 780L, true, true),
        GameItem("game_carrom_blitz", "Carrom Striker Pro", "Board", "Pocket queens and coins in quick physics rounds.", "🪙", "#FFB800", "LUCKY_DICE", 15L, 70L, 1340L, true, false),
        GameItem("game_chess_masters", "Grandmaster Chess", "Strategy", "Blitz 3-minute tactical matches for ranked crowns.", "♟️", "#38BDF8", "TIC_TAC_TOE", 20L, 95L, 890L, true, false),
        GameItem("game_cricket_super", "Cricket Super Over", "Sports", "Smash sixes in high-pressure 6-ball chases.", "🏏", "#10E58B", "COLOR_TAP", 15L, 75L, 2560L, true, true),
        GameItem("game_penalty_kick", "Penalty Shootout", "Sports", "Curve shots past the cyber goalkeeper.", "⚽", "#22C55E", "LUCKY_DICE", 10L, 45L, 1020L, true, false),
        GameItem("game_sniper_ops", "Ghost Sniper Ops", "Action", "Precision target lock & wind compensation.", "🎯", "#FF4D6D", "COLOR_TAP", 25L, 110L, 1480L, true, false),
        GameItem("game_drift_tokyo", "Tokyo Drift X", "Racing", "Chain hairpin drifts for multiplier combos.", "🏁", "#00E5FF", "CAR_RACING", 20L, 90L, 1290L, true, false),
        GameItem("game_pool_8ball", "Neon 8-Ball Pool", "Sports", "Precision bank shots on glowing rails.", "🎱", "#3B82F6", "LUCKY_DICE", 15L, 70L, 1170L, true, false),
        GameItem("game_rummy_gold", "Royal Rummy Gold", "Card", "Build pure sequences and declare fast.", "🃏", "#F59E0B", "LUCKY_DICE", 25L, 115L, 830L, true, false),
        GameItem("game_poker_holdem", "Apex Hold'em", "Card", "High-stakes coin table with bluff emotes.", "♠️", "#EC4899", "LUCKY_DICE", 30L, 150L, 990L, true, false),
        GameItem("game_archery_king", "Archery Wind Master", "Sports", "Hit moving bullseyes at 70 meters.", "🏹", "#10E58B", "COLOR_TAP", 10L, 50L, 560L, true, false),
        GameItem("game_space_invader", "Galaxy Blaster", "Arcade", "Defend the sector against alien fleets.", "🚀", "#8B5CF6", "CAR_RACING", 10L, 60L, 720L, true, false),
        GameItem("game_snakes_ladders", "Snakes & Ladders VIP", "Board", "Classic board climb with instant boosts.", "🐍", "#22C55E", "LUDO", 5L, 35L, 810L, true, false),
        GameItem("game_air_hockey", "Hyper Air Hockey", "Arcade", "Zero-friction neon puck duels.", "🏒", "#00E5FF", "COLOR_TAP", 10L, 55L, 610L, true, false),
        GameItem("game_word_dash", "Word Dash Global", "Puzzle", "Unscramble multilingual clues against the clock.", "🔤", "#F472B6", "TRIVIA", 5L, 40L, 470L, true, false),
        GameItem("game_memory_matrix", "Memory Matrix", "Puzzle", "Recall glowing tile patterns at speed.", "🧩", "#38BDF8", "TIC_TAC_TOE", 10L, 45L, 530L, true, false),
        GameItem("game_mines_pro", "Cyber Minesweeper", "Strategy", "Clear sectors without detonating energy mines.", "💣", "#FF4D6D", "LUCKY_DICE", 15L, 85L, 670L, true, false),
        GameItem("game_dragon_quest", "Dragon Clash RPG", "Battle Royale", "Boss raid waves with squad voice chat.", "🐉", "#FF2D95", "BATTLE_ROYALE", 25L, 130L, 1650L, true, false),
        GameItem("game_fruit_nova", "Fruit Nova Slice", "Arcade", "Combo-slice neon fruits in 30-second blitz.", "🍉", "#10E58B", "COLOR_TAP", 5L, 35L, 890L, true, false)
    )
}
