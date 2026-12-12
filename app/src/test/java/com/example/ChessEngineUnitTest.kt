package com.example

import com.example.chess.ChessPosition
import com.example.chess.ChessTrapsCatalog
import com.example.chess.GameStatus
import com.example.chess.OpeningCatalog
import com.example.chess.PuzzleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineUnitTest {

    @Test
    fun initialPosition_hasExactly20LegalMoves() {
        val pos = ChessPosition.initial()
        assertEquals(20, pos.legalMoves().size)
    }

    @Test
    fun scholarsMate_detectsCheckmate() {
        var pos = ChessPosition.initial()
        val moves = listOf("e4", "e5", "Bc4", "Nc6", "Qh5", "Nf6", "Qxf7#")
        for (san in moves) {
            val applied = pos.applySan(san)
            assertNotNull("Move $san should be legal", applied)
            pos = applied!!.second
        }
        assertEquals(GameStatus.CHECKMATE, pos.gameStatus())
    }

    @Test
    fun allPuzzles_haveValidFenAndLegalSolutionLines() {
        for (puzzle in PuzzleCatalog.allPuzzles) {
            var pos = ChessPosition.fromFen(puzzle.fen)
            assertNotNull("Puzzle ${puzzle.id} FEN must parse", pos)
            assertTrue("Puzzle ${puzzle.id} must have >=1 solution move", puzzle.solutionUci.isNotEmpty())
            for (uci in puzzle.solutionUci) {
                val applied = pos!!.applyUci(uci)
                assertNotNull("Puzzle ${puzzle.id} move $uci must be legal in ${pos.toFen()}", applied)
                pos = applied!!.second
            }
        }
    }

    @Test
    fun allOpenings_haveValidLegalSanSequences() {
        for (opening in OpeningCatalog.allOpenings) {
            var pos = ChessPosition.initial()
            assertTrue("Opening ${opening.id} must have moves", opening.movesSan.isNotEmpty())
            for (san in opening.movesSan) {
                val applied = pos.applySan(san)
                assertNotNull("Opening ${opening.id} move $san must be legal", applied)
                pos = applied!!.second
            }
        }
    }

    @Test
    fun allTraps_haveValidLegalSanSequences() {
        for (trap in ChessTrapsCatalog.allTraps) {
            var pos = ChessPosition.initial()
            assertTrue("Trap ${trap.id} must have moves", trap.movesSan.isNotEmpty())
            for (san in trap.movesSan) {
                val applied = pos.applySan(san)
                assertNotNull("Trap ${trap.id} move $san must be legal in ${pos.toFen()}", applied)
                pos = applied!!.second
            }
        }
    }
}
