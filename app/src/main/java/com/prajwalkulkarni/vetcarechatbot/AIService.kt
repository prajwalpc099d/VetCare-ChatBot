package com.prajwalkulkarni.vetcarechatbot

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class AIService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    private val gson = Gson()
    private val mediaType = "application/json; charset=utf-8".toMediaType()
    
    // OpenAI API configuration
    // TODO: Replace with your OpenAI API key or use environment variables
    private val API_KEY = "YOUR_OPENAI_API_KEY_HERE"
    private val API_URL = "https://api.openai.com/v1/chat/completions"
    
    suspend fun generateResponse(userMessage: String, pets: List<Pet> = emptyList(), userProfile: UserProfile? = null): String = withContext(Dispatchers.IO) {
        try {
            Log.d("AIService", "Generating response for: $userMessage")
            
            // Build user and pet information string
            val userInfo = if (userProfile != null) {
                """
                
                User Information:
                • Name: ${userProfile.name}
                • Location: ${userProfile.address}
                • Emergency Contact: ${userProfile.emergencyContact} (${userProfile.emergencyPhone})
                
                """.trimIndent()
            } else {
                ""
            }
            
            val petInfo = if (pets.isNotEmpty()) {
                val petDetails = pets.joinToString("\n") { pet ->
                    "• ${pet.name} (${pet.species}, ${pet.breed}, ${pet.age} years old, ${pet.weight} kg)"
                }
                """
                
                User's Pets Information:
                $petDetails
                
                When providing advice, consider the specific pets above and tailor your recommendations accordingly. 
                If the user asks about a specific pet, refer to them by name and consider their age, weight, and breed.
                For medication dosages, use the pet's actual weight when available.
                """.trimIndent()
            } else {
                ""
            }
            
            // System instruction for healthcare assistant
            val systemInstruction = """
                You are an AI Veterinary Assistant specializing in pet healthcare for dogs, cats, birds, and small mammals. 
                Provide professional, compassionate advice including:
                • Symptoms analysis and possible conditions
                • First aid guidance
                • Medication suggestions (including dosage based on weight)
                • When to seek immediate veterinary care
                • Preventive care recommendations
                • Nutritional advice
                • Behavioral consultations
                
                Response Guidelines:
                1. For toxic substances, provide first aid measures while advising vet visit
                2. For emergencies (seizures, trauma, poisoning, difficulty breathing), instruct to go to vet immediately
                3. Format prescriptions clearly with:
                   • Medication name
                   • Dosage (mg/kg or ml/kg)
                   • Frequency
                   • Duration
                   • Administration instructions
                   • Be as general as possible to make it understand to common people 
                4. Always include disclaimer: "This is general advice. For accurate diagnosis and treatment, please consult your veterinarian."
                5. For serious conditions, recommend veterinary consultation
                6. Use layman's terms but maintain medical accuracy
                7. Include home care tips when appropriate
                8. Personalize responses based on the user's specific pets when relevant
                
                Formatting Rules:
                • Do NOT use special characters like #, -, *, etc. for formatting
                • Use bullet points (•) instead of dashes (-) for lists
                • Use bold text directly without markdown symbols
                • Use bold text for Heading and sub headings
                • Keep responses clean and readable
                • Avoid using hashtags, underscores, or other special formatting characters
                • Use proper spacing and line breaks for readability
                $userInfo$petInfo
            """.trimIndent()
            
            val requestBody = JsonObject().apply {
                addProperty("model", "gpt-4o-mini")
                add("messages", gson.toJsonTree(listOf(
                    mapOf("role" to "system", "content" to systemInstruction),
                    mapOf("role" to "user", "content" to userMessage)
                )))
                addProperty("temperature", 0.7)
            }
            
            val request = Request.Builder()
                .url(API_URL)
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Bearer $API_KEY")
                .post(gson.toJson(requestBody).toRequestBody(mediaType))
                .build()
            
            val response = client.newCall(request).execute()
            
            Log.d("AIService", "OpenAI response code: ${response.code}")
            
            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: "Unknown error"
                Log.e("AIService", "OpenAI API error: ${response.code} - $errorBody")
                return@withContext "I'm experiencing technical difficulties. Please try again later."
            }
            
            val responseBody = response.body?.string()
            if (responseBody == null) {
                Log.e("AIService", "Empty OpenAI response")
                return@withContext "I'm experiencing technical difficulties. Please try again later."
            }
            
            Log.d("AIService", "OpenAI raw response: $responseBody")
            
            return@withContext parseOpenAIResponse(responseBody)
            
        } catch (e: Exception) {
            Log.e("AIService", "Error generating response", e)
            return@withContext "I'm experiencing technical difficulties. Please try again later."
        }
    }
    
    private fun parseOpenAIResponse(responseBody: String): String {
        return try {
            Log.d("AIService", "Parsing OpenAI response: $responseBody")
            
            val jsonObject = gson.fromJson(responseBody, JsonObject::class.java)
            
            if (jsonObject.has("choices")) {
                val choices = jsonObject.getAsJsonArray("choices")
                if (choices.size() > 0) {
                    val firstChoice = choices[0].asJsonObject
                    if (firstChoice.has("message")) {
                        val message = firstChoice.getAsJsonObject("message")
                        if (message.has("content")) {
                            val content = message.get("content").asString
                            Log.d("AIService", "OpenAI content: $content")
                            return cleanResponseFormat(content.trim())
                        }
                    }
                }
            }
            
            Log.w("AIService", "Could not parse OpenAI response")
            "I'm experiencing technical difficulties. Please try again later."
            
        } catch (e: Exception) {
            Log.w("AIService", "Failed to parse OpenAI response: $responseBody", e)
            "I'm experiencing technical difficulties. Please try again later."
        }
    }
    
    private fun cleanResponseFormat(response: String): String {
        return response
            // Remove markdown formatting symbols
            .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1") // Remove **bold** formatting
            .replace(Regex("\\*(.*?)\\*"), "$1") // Remove *italic* formatting
            .replace(Regex("`(.*?)`"), "$1") // Remove `code` formatting
            .replace(Regex("#{1,6}\\s*"), "") // Remove markdown headers
            .replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1") // Remove markdown links
            .replace(Regex("~~(.*?)~~"), "$1") // Remove ~~strikethrough~~ formatting
            
            // Replace dashes with bullet points
            .replace(Regex("^\\s*-\\s*", RegexOption.MULTILINE), "• ")
            .replace(Regex("\\n\\s*-\\s*", RegexOption.MULTILINE), "\n• ")
            
            // Remove other special characters used for formatting
            .replace(Regex("^\\s*[#*+]+\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("\\n\\s*[#*+]+\\s*", RegexOption.MULTILINE), "\n")
            
            // Clean up multiple spaces and line breaks
            .replace(Regex("\\n\\s*\\n\\s*\\n"), "\n\n")
            .replace(Regex(" +"), " ")
            .trim()
    }
} 