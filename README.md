# AI Healthcare Assistant

A simple Android chatbot for healthcare information, powered by OpenAI's GPT-4o-mini model. Provides general health information, symptom guidance, and wellness tips while emphasizing the importance of consulting healthcare professionals for serious concerns.

## Features

- **Direct OpenAI Integration**: Uses GPT-4o-mini model for healthcare responses
- **Healthcare Focus**: Specialized in human medicine and wellness
- **Safety First**: Always advises consulting healthcare professionals for serious concerns
- **Simple Interface**: Clean, intuitive chat interface
- **Real-time Responses**: Instant AI-powered responses
- **Professional Guidance**: Empathetic yet professional healthcare information

## How It Works

The app uses **direct OpenAI API integration** for healthcare assistance:

1. **User Input**: User types health-related questions
2. **OpenAI Processing**: Sends request to GPT-4o-mini with healthcare instructions
3. **Response Generation**: AI generates appropriate healthcare guidance
4. **Safety Checks**: Always emphasizes consulting professionals for serious issues

## Setup Instructions

### 1. Build and Run
1. Clone or download the project
2. Open in Android Studio
3. Sync project with Gradle files
4. Build and run on your Android device or emulator

**The app is ready to use immediately with the included API key!**

## Usage

1. **Start Chatting**: The app welcomes you with healthcare assistant information
2. **Ask Health Questions**: Type any health-related questions or concerns
3. **Get Professional Guidance**: Receive informative, empathetic responses
4. **Follow Recommendations**: Always consult healthcare professionals for serious concerns

## Healthcare Capabilities

The app can help with:
- **General Health Information**: Basic health facts and wellness tips
- **Symptom Discussion**: Understanding common symptoms and their possible causes
- **Preventive Care**: Lifestyle and wellness recommendations
- **Medication Information**: General guidance about medications (not prescribing)
- **Emergency Awareness**: Recognizing when to seek immediate medical attention

## Safety Guidelines

The AI assistant follows strict safety protocols:

1. **Emergency Recognition**: Always advises calling emergency services for serious symptoms
2. **Professional Consultation**: Emphasizes consulting healthcare professionals
3. **No Diagnosis**: Only suggests possibilities, never makes definitive diagnoses
4. **Clear Disclaimers**: Always clarifies it's not a doctor
5. **Conservative Approach**: When unsure, recommends professional consultation

## Example Conversations

**User**: "I have a headache"
**Bot**: "I'm sorry to hear you have a headache. There are many possible causes, from stress and dehydration to more serious conditions. How long have you had it, and are there any other symptoms? For severe or persistent headaches, I recommend consulting a healthcare professional."

**User**: "What are the symptoms of a heart attack?"
**Bot**: "Heart attack symptoms can include chest pain or pressure, shortness of breath, pain in the arms, neck, or jaw, nausea, and cold sweats. If you or someone else is experiencing these symptoms, call emergency services immediately. This is a medical emergency that requires immediate attention."

**User**: "How can I improve my sleep?"
**Bot**: "Good sleep hygiene includes maintaining a regular sleep schedule, creating a comfortable sleep environment, avoiding screens before bedtime, and limiting caffeine and alcohol. Regular exercise and stress management techniques can also help. If you're consistently having trouble sleeping, consider consulting a healthcare professional."

## Technical Details

- **AI Model**: OpenAI GPT-4o-mini
- **API Integration**: Direct OpenAI API calls
- **Response Time**: Real-time AI processing
- **Network**: HTTPS requests with OkHttp
- **Async Processing**: Coroutines for non-blocking operations
- **Error Handling**: Graceful error handling for network issues

## Privacy & Security

- **API Key**: Included in the app (for demonstration purposes)
- **Data Transmission**: All requests use HTTPS encryption
- **No Local Storage**: Messages are not stored permanently
- **OpenAI Privacy**: Subject to OpenAI's privacy policy

## Important Disclaimers

- **Not a Doctor**: This AI assistant is not a healthcare professional
- **General Information Only**: Provides general health information, not medical advice
- **Professional Consultation**: Always consult healthcare professionals for medical concerns
- **Emergency Situations**: Call emergency services for serious symptoms
- **No Diagnosis**: The AI does not diagnose medical conditions

## Troubleshooting

### App Not Responding
- Check your internet connection
- The app requires internet to connect to OpenAI
- Try asking again in a few moments

### Build Errors
- Sync project with Gradle files
- Clean and rebuild project
- Check that all dependencies are resolved

## License

This project is for educational purposes. The app uses OpenAI's API and is subject to OpenAI's terms of service. Always consult healthcare professionals for medical advice. 