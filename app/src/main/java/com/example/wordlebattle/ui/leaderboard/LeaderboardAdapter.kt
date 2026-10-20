package com.example.wordlebattle.ui.leaderboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.wordlebattle.R
import com.example.wordlebattle.data.repository.LeaderboardEntry
import com.example.wordlebattle.databinding.ItemLeaderboardEntryBinding
import java.util.Locale

class LeaderboardAdapter(
    private var entries: List<LeaderboardEntry> = emptyList()
) : RecyclerView.Adapter<LeaderboardAdapter.ViewHolder>() {

    fun submitList(newList: List<LeaderboardEntry>) {
        entries = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLeaderboardEntryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(entries[position], position)
    }

    override fun getItemCount(): Int = entries.size

    class ViewHolder(private val binding: ItemLeaderboardEntryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: LeaderboardEntry, rankIndex: Int) {
            val ctx = itemView.context
            val medals = listOf("🥇", "🥈", "🥉")

            binding.tvRank.text = if (rankIndex < 3) medals[rankIndex] else "${rankIndex + 1}"

            binding.tvUsername.text = if (entry.isMe) "${entry.username} (bạn)" else entry.username
            binding.tvUsername.setTextColor(
                if (entry.isMe) ContextCompat.getColor(ctx, R.color.green_primary)
                else ContextCompat.getColor(ctx, R.color.text_white)
            )

            binding.tvUserSub.text = "${entry.gamesPlayed} ván · ${entry.wins} thắng"
            binding.tvScore.text = String.format(Locale.US, "%.1f", entry.totalScore)
            binding.tvAvgOpp.text = String.format(Locale.US, "%.1f", entry.avgOpponentScore)

            binding.tvAvgGuesses.text = if (entry.avgGuessesWin < 900) {
                String.format(Locale.US, "%.1f", entry.avgGuessesWin)
            } else "—"

            binding.tvAvgTime.text = if (entry.avgTimeWin < 9000) {
                String.format(Locale.US, "%.0fs", entry.avgTimeWin)
            } else "—"

            val firstLetter = entry.username.firstOrNull()?.uppercase() ?: "?"
            binding.tvAvatarLetter.text = firstLetter

            if (entry.isMe) {
                binding.avatarBox.setBackgroundResource(R.drawable.bg_avatar_lb_me)
                binding.tvAvatarLetter.setTextColor(ContextCompat.getColor(ctx, R.color.bg_main))
                binding.itemContainer.setBackgroundColor(ContextCompat.getColor(ctx, R.color.green_bg_subtle))
            } else {
                binding.avatarBox.setBackgroundResource(R.drawable.bg_avatar_lb_other)
                binding.tvAvatarLetter.setTextColor(ContextCompat.getColor(ctx, R.color.text_slate_400))
                binding.itemContainer.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
        }
    }
}
