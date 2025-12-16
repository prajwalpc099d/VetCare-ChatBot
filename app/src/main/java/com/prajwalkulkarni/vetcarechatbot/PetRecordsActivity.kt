package com.prajwalkulkarni.vetcarechatbot

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.*



class PetRecordsActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    private val pets = mutableListOf<Pet>()
    private val healthRecords = mutableListOf<HealthRecord>()
    private lateinit var petAdapter: PetAdapter
    private lateinit var recordsAdapter: HealthRecordAdapter
    private var selectedPetId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pet_records)

        auth = FirebaseAuth.getInstance()

        // Check if user is authenticated
        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setupRecyclerViews()
        setupButtons()
        // Load pets from Firestore
        loadPetsFromFirestore()
    }

    private fun setupRecyclerViews() {
        // Setup pets RecyclerView
        val petsRecyclerView = findViewById<RecyclerView>(R.id.recyclerViewPets)
        petAdapter = PetAdapter(pets) { pet ->
            selectedPetId = pet.id
            updateRecordsList()
            updatePetInfo(pet)
        }
        petsRecyclerView.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        petsRecyclerView.adapter = petAdapter

        // Setup records RecyclerView
        val recordsRecyclerView = findViewById<RecyclerView>(R.id.recyclerViewRecords)
        recordsAdapter = HealthRecordAdapter(emptyList())
        recordsRecyclerView.layoutManager = LinearLayoutManager(this)
        recordsRecyclerView.adapter = recordsAdapter
        
        // Load existing pets from PetDataManager
        // This is now handled in loadPetsFromFirestore()
    }
    
    private fun loadPetsFromFirestore() {
        lifecycleScope.launch {
            try {
                val success = PetDataManager.loadPetsForCurrentUser()
                if (success) {
                    // Update UI with loaded data
                    val currentUserId = auth.currentUser?.uid ?: return@launch
                    val userPets = PetDataManager.getPetsForUser(currentUserId)
                    pets.clear()
                    pets.addAll(userPets)
                    petAdapter.notifyDataSetChanged()
                    
                    // Load health records
                    val userRecords = PetDataManager.getHealthRecordsForUser(currentUserId)
                    healthRecords.clear()
                    healthRecords.addAll(userRecords)
                    
                    // Select first pet if available
                    if (pets.isNotEmpty() && selectedPetId == null) {
                        selectedPetId = pets.first().id
                        updatePetInfo(pets.first())
                        updateRecordsList()
                    }
                } else {
                    Toast.makeText(this@PetRecordsActivity, "Failed to load pets from cloud", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("PetRecordsActivity", "Error loading pets from Firestore", e)
                Toast.makeText(this@PetRecordsActivity, "Error loading pets", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupButtons() {
        findViewById<ImageButton>(R.id.btnAddPet).setOnClickListener {
            showAddPetDialog()
        }

        findViewById<ImageButton>(R.id.btnAddRecord).setOnClickListener {
            if (selectedPetId != null) {
                showAddRecordDialog()
            } else {
                Toast.makeText(this, "Please select a pet first", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            finish()
        }
    }

    private fun showAddPetDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_pet, null)
        val etName = dialogView.findViewById<EditText>(R.id.etPetName)
        val etSpecies = dialogView.findViewById<EditText>(R.id.etPetSpecies)
        val etBreed = dialogView.findViewById<EditText>(R.id.etPetBreed)
        val etAge = dialogView.findViewById<EditText>(R.id.etPetAge)
        val etWeight = dialogView.findViewById<EditText>(R.id.etPetWeight)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Add New Pet")
            .setView(dialogView)
            .setPositiveButton("Add", null) // Set to null initially
            .setNegativeButton("Cancel", null)
            .create()
        
        dialog.setOnShowListener {
            val addButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            addButton.setOnClickListener {
                val name = etName.text.toString().trim()
                val species = etSpecies.text.toString().trim()
                val breed = etBreed.text.toString().trim()
                val age = etAge.text.toString().trim()
                val weight = etWeight.text.toString().trim()

                if (name.isNotEmpty() && species.isNotEmpty()) {
                    val pet = Pet(
                        name = name,
                        species = species,
                        breed = breed,
                        age = age,
                        weight = weight,
                        ownerId = auth.currentUser?.uid ?: ""
                    )
                    
                    lifecycleScope.launch {
                        val success = PetDataManager.addPet(pet)
                        if (success) {
                            pets.add(pet)
                            petAdapter.notifyItemInserted(pets.size - 1)
                            
                            if (selectedPetId == null) {
                                selectedPetId = pet.id
                                updatePetInfo(pet)
                            }
                            dialog.dismiss()
                        } else {
                            Toast.makeText(this@PetRecordsActivity, "Failed to add pet to cloud", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    Toast.makeText(this, "Please fill in pet name and species", Toast.LENGTH_SHORT).show()
                }
            }
        }
        
        dialog.show()
    }

    private fun showAddRecordDialog() {
        val recordTypes = arrayOf("Vaccination", "Medication", "Appointment", "Checkup")
        
        AlertDialog.Builder(this)
            .setTitle("Select Record Type")
            .setItems(recordTypes) { _, which ->
                val type = recordTypes[which].lowercase()
                showAddRecordDetailsDialog(type)
            }
            .show()
    }

    private fun showAddRecordDetailsDialog(type: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_record, null)
        val etTitle = dialogView.findViewById<EditText>(R.id.etRecordTitle)
        val etDescription = dialogView.findViewById<EditText>(R.id.etRecordDescription)
        val etVetName = dialogView.findViewById<EditText>(R.id.etVetName)
        val etNextDue = dialogView.findViewById<EditText>(R.id.etNextDue)

        // Set hints based on type
        when (type) {
            "vaccination" -> {
                etTitle.hint = "Vaccine Name (e.g., Rabies, DHPP)"
                etDescription.hint = "Notes about the vaccination"
                etNextDue.hint = "Next due date (optional)"
            }
            "medication" -> {
                etTitle.hint = "Medication Name"
                etDescription.hint = "Dosage and instructions"
                etNextDue.hint = "Refill date (optional)"
            }
            "appointment" -> {
                etTitle.hint = "Appointment Type"
                etDescription.hint = "Reason for visit"
                etNextDue.hint = "Follow-up date (optional)"
            }
            "checkup" -> {
                etTitle.hint = "Checkup Type"
                etDescription.hint = "Findings and recommendations"
                etNextDue.hint = "Next checkup date (optional)"
            }
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Add ${type.replaceFirstChar { it.uppercase() }} Record")
            .setView(dialogView)
            .setPositiveButton("Add", null)
            .setNegativeButton("Cancel", null)
            .create()
        
        dialog.setOnShowListener {
            val addButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            addButton.setOnClickListener {
                val title = etTitle.text.toString().trim()
                val description = etDescription.text.toString().trim()
                val vetName = etVetName.text.toString().trim()
                val nextDue = etNextDue.text.toString().trim()

                if (title.isNotEmpty()) {
                    val record = HealthRecord(
                        petId = selectedPetId!!,
                        type = type,
                        title = title,
                        description = description,
                        date = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date()),
                        nextDue = if (nextDue.isNotEmpty()) nextDue else null,
                        vetName = if (vetName.isNotEmpty()) vetName else null
                    )
                    
                    lifecycleScope.launch {
                        val success = PetDataManager.addHealthRecord(record)
                        if (success) {
                            healthRecords.add(record)
                            updateRecordsList()
                            dialog.dismiss()
                        } else {
                            Toast.makeText(this@PetRecordsActivity, "Failed to add record to cloud", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    Toast.makeText(this, "Please fill in the title", Toast.LENGTH_SHORT).show()
                }
            }
        }
        
        dialog.show()
    }

    private fun updateRecordsList() {
        val filteredRecords = healthRecords.filter { it.petId == selectedPetId }
        recordsAdapter.updateRecords(filteredRecords)
    }

    private fun updatePetInfo(pet: Pet) {
        findViewById<TextView>(R.id.tvPetName).text = pet.name
        findViewById<TextView>(R.id.tvPetDetails).text = "${pet.species} • ${pet.breed} • ${pet.age} years • ${pet.weight} kg"
    }

    // Removed loadSampleData() function - no predefined data
}

class PetAdapter(
    private val pets: List<Pet>,
    private val onPetClick: (Pet) -> Unit
) : RecyclerView.Adapter<PetAdapter.PetViewHolder>() {

    class PetViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvPetName)
        val tvSpecies: TextView = view.findViewById(R.id.tvPetSpecies)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PetViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pet, parent, false)
        return PetViewHolder(view)
    }

    override fun onBindViewHolder(holder: PetViewHolder, position: Int) {
        val pet = pets[position]
        holder.tvName.text = pet.name
        holder.tvSpecies.text = pet.species
        holder.itemView.setOnClickListener { onPetClick(pet) }
    }

    override fun getItemCount() = pets.size
}

class HealthRecordAdapter(
    private var records: List<HealthRecord>
) : RecyclerView.Adapter<HealthRecordAdapter.RecordViewHolder>() {

    class RecordViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvRecordTitle)
        val tvDescription: TextView = view.findViewById(R.id.tvRecordDescription)
        val tvDate: TextView = view.findViewById(R.id.tvRecordDate)
        val tvType: TextView = view.findViewById(R.id.tvRecordType)
        val tvNextDue: TextView = view.findViewById(R.id.tvNextDue)
        val tvVetName: TextView = view.findViewById(R.id.tvVetName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_health_record, parent, false)
        return RecordViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        val record = records[position]
        holder.tvTitle.text = record.title
        holder.tvDescription.text = record.description
        holder.tvDate.text = record.date
        holder.tvType.text = record.type.replaceFirstChar { it.uppercase() }
        
        if (record.nextDue != null) {
            holder.tvNextDue.text = "Next: ${record.nextDue}"
            holder.tvNextDue.visibility = View.VISIBLE
        } else {
            holder.tvNextDue.visibility = View.GONE
        }
        
        if (record.vetName != null) {
            holder.tvVetName.text = "Vet: ${record.vetName}"
            holder.tvVetName.visibility = View.VISIBLE
        } else {
            holder.tvVetName.visibility = View.GONE
        }
    }

    override fun getItemCount() = records.size

    fun updateRecords(newRecords: List<HealthRecord>) {
        records = newRecords
        notifyDataSetChanged()
    }
} 