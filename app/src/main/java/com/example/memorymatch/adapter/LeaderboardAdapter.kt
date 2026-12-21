package com.example.memorymatch.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.memorymatch.databinding.ItemLeaderboardBinding
import com.example.memorymatch.model.GameScore

class LeaderboardAdapter :
    RecyclerView.Adapter<LeaderboardAdapter.LeaderboardViewHolder>() {

    private val scores = mutableListOf<GameScore>()

    fun submitList(newScores: List<GameScore>) {
        scores.clear()
        scores.addAll(newScores)
        notifyDataSetChanged()
    }

    inner class LeaderboardViewHolder(
        private val binding: ItemLeaderboardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(score: GameScore, position: Int) {

            binding.tvRank.text = "#${position + 1}"
            binding.tvPlayerName.text = score.playerName
            binding.tvScore.text = "Score: ${score.score}"
            binding.tvDifficulty.text = score.difficulty
            binding.tvMoves.text = "Moves: ${score.moves}"

            // ⭐⭐☆ style: earned stars filled, the rest empty.
            val earned = score.stars.coerceIn(0, 3)
            binding.tvStars.text =
                "⭐".repeat(earned) + "☆".repeat(3 - earned)

            val minutes = score.completionTimeSeconds / 60
            val seconds = score.completionTimeSeconds % 60

            binding.tvTime.text =
                "Time: %02d:%02d".format(minutes, seconds)
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): LeaderboardViewHolder {

        val binding = ItemLeaderboardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return LeaderboardViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: LeaderboardViewHolder,
        position: Int
    ) {
        holder.bind(scores[position], position)
    }

    override fun getItemCount(): Int = scores.size
}