# YourFitnessDiary

YourFitnessDiary is an Android fitness and nutrition tracking application developed as part of a university software engineering project (circa 2024–2025).

The app combines three core areas:

- Food tracking via barcode scanning and manual input  
- Step tracking via Google Fit  
- Daily calorie balance and goal management  

It helps users track what they eat, how active they are, and how their daily calorie balance evolves in a single, offline-capable workflow.

---

## Features

### Food & Nutrition

- Scan food barcodes and fetch nutrition data from Open Food Facts  
- Manually enter foods if no barcode is available  
- Create custom food items with:
  - Name  
  - Brand  
  - Calories, carbohydrates, fat, protein  
  - Portion size and unit  
- Maintain two lists:
  - Food List – all known foods  
  - Daily List – foods consumed today  
- Search within the food list  
- Add foods from the food list to the daily list  
- Edit existing food entries  
- Delete entries via swipe gestures  
- Adjust portion sizes with automatic recalculation  
- Display calories and macronutrients per item  
- Graceful error handling for:
  - Invalid barcodes  
  - Missing internet connection  

### Daily Tracking

- Track today’s:
  - Consumed calories  
  - Burned calories  
  - Carbohydrates, fats, protein  
- Add burned calories manually (activities)  
- Set and change a daily calorie goal  
- Live calculation of:
  - Intake  
  - Burn  
  - Remaining balance  
- “Close Day” workflow:
  - Show daily summary  
  - Compare target vs. result  
  - Reset all daily entries  
  - Prepare the app for the next day  

### Activity & Steps

- Optional Google login  
- Automatic step tracking via Google Fit  
- Display of current step count  
- Step-based calorie burn estimation  

### User Experience

- Fully touch-driven interface  
- Fullscreen activities with modal popups  
- Clear navigation flow between lists and popups  
- Offline-friendly behavior with informative dialogs  

---

## Requirements

### Runtime

- Android 9.0 (API 28) or higher  
- Device with:
  - Camera (for barcode scanning)  
  - Internet access  
  - Motion sensors (for steps via Google Fit)  

### Development

- Android Studio (Giraffe or newer recommended)  
- JDK 17  
- Gradle 8.5+  
- Android SDK 33  

---

## Project Setup

1) Clone the repository:
   git clone <your-repo-url>

2) Open the project root folder in Android Studio:
   your-fitness-diary/

3) Let Gradle sync finish.

4) Ensure in app/build.gradle:
   android {
       namespace "com.studienarbeit.YourFitnessDiary"
   }

5) Build from terminal (optional):
   ./gradlew build

6) Run on:
   - Physical device (recommended)  
   - Emulator with Google Play Services  

---

## First Start

1. Launch the app.  
2. Set your daily calorie goal.  
3. (Optional) Sign in with Google to enable step tracking.  
4. Add foods:
   - Scan barcodes  
   - Create custom items  
5. Add consumed items to the daily list.  
6. Add activities if needed.  
7. View:
   - Calories consumed  
   - Calories burned  
   - Remaining balance  
8. At the end of the day:
   - Use Close Day to reset and archive values.  

---

## Emulator Navigation Recommendation

When testing the application on an Android emulator, it is strongly recommended to use Google’s classic 3-button navigation instead of gesture navigation.

Gesture navigation requires swipe actions from the very edge of the screen. These gestures are difficult to perform reliably with a mouse cursor in the emulator and often interfere with UI interactions inside the app.

Enable it via:

Settings → System → Navigation mode / System navigation → 3-button navigation

This provides visible Back, Home, and Recent buttons and makes testing significantly easier and more reliable.

---

## Author

Calvin Paunovic
