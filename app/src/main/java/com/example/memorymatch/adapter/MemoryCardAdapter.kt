package com.example.memorymatch.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.memorymatch.databinding.ItemMemoryCardBinding
import com.example.memorymatch.model.MemoryCard

class MemoryCardAdapter(
    private val onCardClick: (Int) -> Unit
) : RecyclerView.Adapter<MemoryCardAdapter.CardViewHolder>() {

    private var cards = emptyList<MemoryCard>()

    inner class CardViewHolder(
        val binding: ItemMemoryCardBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): CardViewHolder {

        val binding = ItemMemoryCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return CardViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: CardViewHolder,
        position: Int
    ) {

        val card = cards[position]
        val binding = holder.binding

        binding.tvCardImage.text =
            if (card.isFaceUp || card.isMatched) {
                card.image
            } else {
                "?"
            }

        binding.cardContainer.setCardBackgroundColor(
            when {
                card.isMatched -> Color.parseColor("#C8F7D2")
                card.isHinted -> Color.parseColor("#FFE082")
                card.isFaceUp -> Color.parseColor("#DCEBFF")
                else -> Color.parseColor("#FFFFFF")
            }
        )

        binding.cardContainer.alpha =
            if (card.isMatched) 0.65f else 1f

        binding.cardContainer.setOnClickListener {
            if (!card.isMatched && !card.isFaceUp) {
                onCardClick(card.id)
            }
        }
    }

    override fun getItemCount(): Int = cards.size

    fun submitCards(newCards: List<MemoryCard>) {
        cards = newCards
        notifyDataSetChanged()
    }
}
