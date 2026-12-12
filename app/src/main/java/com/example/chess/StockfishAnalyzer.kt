package com.example.chess

import android.util.Log
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@JsonClass(generateAdapter = true)
data class StockfishOnlineResponse(
    val success: Boolean = false,
    val evaluation: Double? = null,
    val mate: Int? = null,
    val bestmove: String? = null,
    val continuation: String? = null
)

@JsonClass(generateAdapter = true)
data class LichessCloudEvalResponse(
    val fen: String? = null,
    val depth: Int = 0,
    val pvs: List<LichessPv> = emptyList()
)

@JsonClass(generateAdapter = true)
data class LichessPv(
    val moves: String = "",
    val cp: Int? = null,
    val mate: Int? = null
)

interface StockfishOnlineApi {
    @GET("api/s/v2.php")
    suspend fun evaluate(
        @Query("fen") fen: String,
        @Query("depth") depth: Int = 12
    ): StockfishOnlineResponse
}

interface LichessCloudApi {
    @GET("api/cloud-eval")
    suspend fun cloudEval(
        @Query("fen") fen: String,
        @Query("multiPv") multiPv: Int = 1
    ): LichessCloudEvalResponse
}

/**
 * Real Stockfish analysis engine service:
 * 1. Queries live Stockfish 16 REST engine (stockfish.online) for instant deep evaluation & PV.
 * 2. Falls back to Lichess Stockfish Cloud Eval if available.
 * 3. Guarantees instant, zero-failure fallback to LocalSearchEngine when offline.
 */
class StockfishAnalyzer {

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .writeTimeout(4, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stockfishApi: StockfishOnlineApi = Retrofit.Builder()
        .baseUrl("https://stockfish.online/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(StockfishOnlineApi::class.java)

    private val lichessApi: LichessCloudApi = Retrofit.Builder()
        .baseUrl("https://lichess.org/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(LichessCloudApi::class.java)

    private val evalCache = java.util.concurrent.ConcurrentHashMap<String, EngineEvaluation>()

    fun clearCache(): Int {
        val count = evalCache.size
        evalCache.clear()
        return count
    }

    fun cacheSize(): Int = evalCache.size

    suspend fun evaluate(
        position: ChessPosition,
        depth: Int = 12,
        bypassCache: Boolean = false
    ): EngineEvaluation = withContext(Dispatchers.IO) {
        val legal = position.legalMoves()
        if (legal.isEmpty()) {
            return@withContext LocalSearchEngine.analyzePosition(position, depth = 1)
        }

        val fen = position.toFen()
        val safeDepth = depth.coerceIn(4, 15)
        val cacheKey = "$fen|$safeDepth"

        if (!bypassCache) {
            evalCache[cacheKey]?.let { return@withContext it }
        }

        // 1. Primary: Stockfish 16 Online Engine
        try {
            val res = stockfishApi.evaluate(fen = fen, depth = safeDepth)
            if (res.success) {
                val parsed = parseStockfishOnline(position, res, safeDepth)
                if (parsed != null) {
                    if (evalCache.size > 150) evalCache.clear()
                    evalCache[cacheKey] = parsed
                    return@withContext parsed
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Stockfish Online unreachable, trying Lichess Cloud Eval: ${e.message}")
        }

        // 2. Secondary: Lichess Stockfish Cloud Eval
        try {
            val cloud = lichessApi.cloudEval(fen = fen, multiPv = 1)
            val topPv = cloud.pvs.firstOrNull()
            if (topPv != null && topPv.moves.isNotBlank()) {
                val uciMoves = topPv.moves.trim().split(Regex("\\s+"))
                val pvSan = uciLineToSan(position, uciMoves.take(6))
                val bestUci = uciMoves.firstOrNull()
                return@withContext EngineEvaluation(
                    centipawns = topPv.cp ?: (if ((topPv.mate ?: 0) > 0) 9999 else -9999),
                    mateIn = topPv.mate,
                    bestMoveUci = bestUci,
                    bestMoveSan = pvSan.firstOrNull() ?: bestUci,
                    pvSan = pvSan,
                    depth = cloud.depth,
                    source = EngineSource.LICHESS_CLOUD
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Lichess Cloud Eval unavailable, falling back to LocalSearchEngine: ${e.message}")
        }

        // 3. Offline fallback: Local Alpha-Beta Search Engine
        LocalSearchEngine.analyzePosition(position, depth = 3)
    }

    suspend fun chooseBestMove(
        position: ChessPosition,
        level: DifficultyLevel
    ): ChessMove? = withContext(Dispatchers.IO) {
        val legal = position.legalMoves()
        if (legal.isEmpty()) return@withContext null

        if (level.useStockfishApi) {
            val eval = evaluate(position, depth = level.stockfishDepth)
            val bestUci = eval.bestMoveUci
            if (bestUci != null) {
                val applied = position.applyUci(bestUci)
                if (applied != null) return@withContext applied.first
            }
        }

        LocalSearchEngine.chooseMoveForLevel(position, level)
    }

    private fun parseStockfishOnline(
        position: ChessPosition,
        res: StockfishOnlineResponse,
        depth: Int
    ): EngineEvaluation? {
        val bestMoveToken = res.bestmove
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.let { tokens ->
                val idx = tokens.indexOf("bestmove")
                if (idx >= 0 && idx + 1 < tokens.size) tokens[idx + 1] else tokens.firstOrNull()
            }
            ?.takeIf { it.length >= 4 && it != "(none)" }

        val uciContinuation = res.continuation
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.filter { it.length >= 4 }
            .orEmpty()

        val uciLine = if (uciContinuation.isNotEmpty()) {
            uciContinuation
        } else {
            listOfNotNull(bestMoveToken)
        }

        val pvSan = uciLineToSan(position, uciLine.take(6))
        val mate = res.mate
        val cp = when {
            mate != null -> if (mate > 0) 9999 else -9999
            res.evaluation != null -> (res.evaluation * 100.0).toInt()
            else -> return null
        }

        return EngineEvaluation(
            centipawns = cp,
            mateIn = mate,
            bestMoveUci = bestMoveToken ?: uciLine.firstOrNull(),
            bestMoveSan = pvSan.firstOrNull() ?: bestMoveToken,
            pvSan = pvSan,
            depth = depth,
            source = EngineSource.STOCKFISH_CLOUD
        )
    }

    private fun uciLineToSan(startPos: ChessPosition, uciMoves: List<String>): List<String> {
        val out = mutableListOf<String>()
        var current = startPos
        for (uci in uciMoves) {
            val applied = current.applyUci(uci) ?: break
            out.add(current.moveToSan(applied.first))
            current = applied.second
        }
        return out
    }

    companion object {
        private const val TAG = "StockfishAnalyzer"

        fun classifyMove(evalBeforeWhiteCp: Int, evalAfterWhiteCp: Int, mover: PieceColor): MoveQuality {
            val deltaForMover = if (mover == PieceColor.WHITE) {
                evalAfterWhiteCp - evalBeforeWhiteCp
            } else {
                evalBeforeWhiteCp - evalAfterWhiteCp
            }
            return when {
                deltaForMover >= 120 -> MoveQuality.BRILLIANT
                deltaForMover >= -25 -> MoveQuality.BEST
                deltaForMover >= -75 -> MoveQuality.GOOD
                deltaForMover >= -150 -> MoveQuality.INACCURACY
                deltaForMover >= -300 -> MoveQuality.MISTAKE
                else -> MoveQuality.BLUNDER
            }
        }
    }
}
