package com.prajwalkulkarni.vetcarechatbot

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import android.widget.Button
import com.bumptech.glide.Glide

class VetAdapter(
    private val veterinarians: List<Veterinarian>,
    private val onVetDetailsClick: (Veterinarian) -> Unit,
    private val onBookAppointmentClick: (Veterinarian) -> Unit,
    private val onVetBound: ((Veterinarian, Int) -> Unit)? = null
) : RecyclerView.Adapter<VetAdapter.VetViewHolder>() {

    class VetViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val vetPhoto: ImageView = itemView.findViewById(R.id.imgVetPhoto)
        val vetName: TextView = itemView.findViewById(R.id.tvVetName)
        val vetAddress: TextView = itemView.findViewById(R.id.tvVetAddress)
        val vetDistance: TextView = itemView.findViewById(R.id.tvVetDistance)
        val vetRating: RatingBar = itemView.findViewById(R.id.ratingBarVet)
        val vetSpecialties: TextView = itemView.findViewById(R.id.tvVetSpecialties)
        val vetStatus: TextView = itemView.findViewById(R.id.tvVetStatus)
        val btnBook: Button = itemView.findViewById(R.id.btnBookAppointment)
        val btnCall: Button = itemView.findViewById(R.id.btnCallVet)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VetViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_veterinarian, parent, false)
        return VetViewHolder(view)
    }

    override fun onBindViewHolder(holder: VetViewHolder, position: Int) {
        val vet = veterinarians[position]
        
        holder.vetName.text = vet.name
        holder.vetAddress.text = vet.address
        holder.vetDistance.text = "${String.format("%.1f", vet.distance)} km away"
        holder.vetRating.rating = vet.rating
        holder.vetSpecialties.text = vet.specialties.joinToString(", ")
        
        // Set status (open/closed)
        if (vet.isOpen) {
            holder.vetStatus.text = "Open"
            holder.vetStatus.setTextColor(holder.itemView.context.getColor(android.R.color.holo_green_dark))
        } else {
            holder.vetStatus.text = "Closed"
            holder.vetStatus.setTextColor(holder.itemView.context.getColor(android.R.color.holo_red_dark))
        }
        
        // Load vet photo if available, otherwise show placeholder
        val photoUrl = vet.photoUrl
        if (!photoUrl.isNullOrBlank()) {
            android.util.Log.d("VetAdapter", "Loading image for ${vet.name}: $photoUrl")
            Glide.with(holder.itemView.context)
                .load(photoUrl)
                .placeholder(R.drawable.ic_vet_placeholder)
                .error(R.drawable.ic_vet_placeholder)
                .centerCrop()
                .into(holder.vetPhoto)
        } else {
            android.util.Log.d("VetAdapter", "No photo URL for ${vet.name}, showing placeholder")
            holder.vetPhoto.setImageResource(R.drawable.ic_vet_placeholder)
        }
        holder.vetPhoto.visibility = View.VISIBLE
        
        // Book appointment button - opens appointment booking
        holder.btnBook.setOnClickListener {
            onBookAppointmentClick(vet)
        }
        
        // Call button
        if (vet.phone.isNullOrBlank()) {
            holder.btnCall.visibility = View.GONE
        } else {
            holder.btnCall.visibility = View.VISIBLE
            holder.btnCall.setOnClickListener {
                val intent = android.content.Intent(android.content.Intent.ACTION_DIAL)
                intent.data = android.net.Uri.parse("tel:${vet.phone}")
                holder.itemView.context.startActivity(intent)
            }
        }
        
        // Make image and text views clickable for vet details
        holder.vetPhoto.setOnClickListener {
            onVetDetailsClick(vet)
        }
        
        holder.vetName.setOnClickListener {
            onVetDetailsClick(vet)
        }
        
        holder.vetAddress.setOnClickListener {
            onVetDetailsClick(vet)
        }
        
        holder.vetDistance.setOnClickListener {
            onVetDetailsClick(vet)
        }
        
        holder.vetRating.setOnClickListener {
            onVetDetailsClick(vet)
        }
        
        holder.vetSpecialties.setOnClickListener {
            onVetDetailsClick(vet)
        }
        
        holder.vetStatus.setOnClickListener {
            onVetDetailsClick(vet)
        }

        // Notify when vet is bound (for highlighting on map)
        onVetBound?.invoke(vet, position)
    }

    override fun getItemCount(): Int = veterinarians.size
} 