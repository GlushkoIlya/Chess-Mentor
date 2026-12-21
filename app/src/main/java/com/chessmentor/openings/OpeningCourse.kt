package com.chessmentor.openings

/**
 * Offline repertoire lessons. Each prompt describes a legal position after the listed
 * moves and the opponent's latest move. SAN is intentionally shown as notation,
 * with explanations focused on plans rather than memorising one forced line.
 */
data class OpeningScenario(
    val id: String,
    val opening: String,
    val position: String,
    val opponentMove: String,
    val choices: List<String>,
    val answer: String,
    val explanation: String,
    val followUp: String,
    val fen: String = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
)

data class OpeningCourse(
    val name: String,
    val level: String,
    val goal: String,
    val scenarios: List<OpeningScenario>
)

object OpeningCourses {
    val courses = listOf(
        OpeningCourse(
            name = "Репертуар за белых: 1.e4",
            level = "Начальный · средний",
            goal = "Научись отвечать на главные защиты чёрных после 1.e4. В каждой позиции выбирай ход по плану, а не наугад.",
            scenarios = listOf(
                OpeningScenario(
                    "open-e5", "Открытая игра · 1...e5",
                    "1. e4", "1...e5",
                    listOf("2. Nf3", "2. Bc4", "2. f4", "2. Qh5"),
                    "2. Nf3",
                    "Развивай коня с темпом: он нападает на пешку e5 и помогает подготовить рокировку. Ферзя рано выводить не стоит — соперник может развиваться с нападением на него.",
                    "После 2...Nc6 выбирай план: 3.Bc4 — Итальянская партия.",
                    fen = "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2"
                ),
                OpeningScenario(
                    "italian-main", "Итальянская партия",
                    "1. e4 e5 2. Nf3", "2...Nc6",
                    listOf("3. Bc4", "3. Bb5", "3. d4", "3. Nc3"),
                    "3. Bc4",
                    "Слон направлен на слабое поле f7. Белые быстро развиваются и обычно рокируют коротко. Это начало Итальянской партии.",
                    "После 3...Bc5 можно сыграть 4.c3 и подготовить d4.",
                    fen = "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 0 3"
                ),
                OpeningScenario(
                    "italian-guioco", "Итальянская партия · спокойный центр",
                    "1. e4 e5 2. Nf3 Nc6 3. Bc4", "3...Bc5",
                    listOf("4. c3", "4. Qe2", "4. a3", "4. h3"),
                    "4. c3",
                    "Ход c3 поддерживает продвижение d4. Белые строят пешечный центр и открывают линии для фигур. Не торопись атаковать пешками без развития.",
                    "Если чёрные отвечают 4...Nf6, можно продолжить 5.d4.",
                    fen = "r1bqk1nr/pppp1ppp/2n5/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4"
                ),
                OpeningScenario(
                    "two-knights", "Итальянская партия · защита двух коней",
                    "1. e4 e5 2. Nf3 Nc6 3. Bc4", "3...Nf6",
                    listOf("4. Ng5", "4. d3", "4. d4", "4. Nc3"),
                    "4. Ng5",
                    "Конь создаёт конкретную угрозу f7. Это активный тактический вариант: перед каждым ходом рассчитывай ответ ...d5 и возможные жертвы на f7. Если хочешь спокойную игру, изучай также 4.d3.",
                    "После 4...d5 белые обычно берут 5.exd5.",
                    fen = "r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4"
                ),
                OpeningScenario(
                    "sicilian", "Сицилианская защита · 1...c5",
                    "1. e4", "1...c5",
                    listOf("2. Nf3", "2. d4", "2. Nc3", "2. c3"),
                    "2. Nf3",
                    "Развивай коня и готовь центральное d4. После размена на d4 белые получают активную игру и открытые линии. Сицилианская защита асимметрична: чёрные борются за контригру на ферзевом фланге.",
                    "После 2...d6 или 2...Nc6 часто следует 3.d4.",
                    fen = "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2"
                ),
                OpeningScenario(
                    "sicilian-open", "Сицилианская защита · открытый вариант",
                    "1. e4 c5 2. Nf3", "2...d6",
                    listOf("3. d4", "3. Bc4", "3. c3", "3. d3"),
                    "3. d4",
                    "Открывай центр, пока чёрные не завершили развитие. После cxd4 Nxd4 у белых активные фигуры и пространство. Важно знать типовые планы, а не пытаться запомнить все варианты.",
                    "После 3...cxd4 4.Nxd4 возникает основная позиция открытой Сицилианской.",
                    fen = "rnbqkbnr/pp2pppp/3p4/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 0 3"
                ),
                OpeningScenario(
                    "french", "Французская защита · 1...e6",
                    "1. e4", "1...e6",
                    listOf("2. d4", "2. Nf3", "2. Nc3", "2. f4"),
                    "2. d4",
                    "Занимай центр двумя пешками. Чёрные обычно подрывают его ходом ...d5. Заранее реши, будешь ли поддерживать центр или закрывать его продвижением e5.",
                    "После 2...d5 можно сыграть 3.Nc3 — классическое развитие.",
                    fen = "rnbqkbnr/pppp1ppp/4p3/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2"
                ),
                OpeningScenario(
                    "french-classical", "Французская защита · классическая схема",
                    "1. e4 e6 2. d4", "2...d5",
                    listOf("3. Nc3", "3. exd5", "3. e5", "3. Bd3"),
                    "3. Nc3",
                    "Защищай пешку e4 и развивай фигуру. Чёрные могут разменять пешку d5 или сыграть ...Nf6. Следи за напряжением в центре: не меняй пешки автоматически.",
                    "После 3...Nf6 белые часто поддерживают центр ходом 4.e5.",
                    fen = "rnbqkbnr/ppp2ppp/8/3p4/3PP3/8/PPP2PPP/RNBQKBNR w KQkq - 0 3"
                ),
                OpeningScenario(
                    "caro", "Защита Каро — Канн · 1...c6",
                    "1. e4", "1...c6",
                    listOf("2. d4", "2. Nf3", "2. Nc3", "2. f4"),
                    "2. d4",
                    "Занимай центр. Чёрные готовят ...d5, не ослабляя пешечную структуру. В отличие от Французской защиты, слон c8 обычно получает возможность выйти до ...e6.",
                    "После 2...d5 выбирай 3.Nc3 или 3.e5 в зависимости от желаемого типа позиции.",
                    fen = "rnbqkbnr/pp1ppppp/2p5/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2"
                ),
                OpeningScenario(
                    "caro-classical", "Каро — Канн · классический вариант",
                    "1. e4 c6 2. d4", "2...d5",
                    listOf("3. Nc3", "3. exd5", "3. e5", "3. Bd3"),
                    "3. Nc3",
                    "Развивай коня и усиливай давление на пешку d5. Это классический способ поддержать центр. Помни о возможном ...dxe4 и не оставляй пешку e4 без защиты.",
                    "После 3...dxe4 обычно следует 4.Nxe4.",
                    fen = "rnbqkbnr/pp2pppp/2p5/3p4/3PP3/8/PPP2PPP/RNBQKBNR w KQkq - 0 3"
                ),
                OpeningScenario(
                    "scandinavian", "Скандинавская защита · 1...d5",
                    "1. e4", "1...d5",
                    listOf("2. exd5", "2. e5", "2. Nc3", "2. d3"),
                    "2. exd5",
                    "Прими вызов в центре. После взятия чёрные обычно отвечают ферзём или конём. Не пытайся удержать пешку любой ценой — используй развитие с темпом.",
                    "После 2...Qxd5 ход 3.Nc3 нападает на ферзя и развивается с темпом.",
                    fen = "rnbqkbnr/ppp1pppp/8/3p4/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2"
                ),
                OpeningScenario(
                    "scandinavian-queen", "Скандинавская защита · ранний выход ферзя",
                    "1. e4 d5 2. exd5", "2...Qxd5",
                    listOf("3. Nc3", "3. Nf3", "3. d4", "3. Bc4"),
                    "3. Nc3",
                    "Развивай коня с темпом, одновременно нападая на ферзя. После его отхода продолжай развитие и борись за центр. Не гоняй ферзя пешками, если можно развиваться фигурами.",
                    "После отхода ферзя обычно следуют Nf3 и d4.",
                    fen = "rnb1kbnr/ppp1pppp/8/3q4/8/8/PPPP1PPP/RNBQKBNR w KQkq - 0 3"
                )
            )
        )
    )
}
