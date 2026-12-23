# YourFitnessDiary

YourFitnessDiary is an Android fitness and nutrition tracking application developed as part of a university software engineering project (circa 2024–2025).

The app combines food and activity tracking with a date-based history and a rolling 7-day balance:

- Food tracking via barcode scanning and manual input  
- Activity tracking via manual entries
- Daily calorie balance, goals, and history

Food product data can be looked up through Open Food Facts; the app does not integrate Google Fit.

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

- Browse entries by date in the daily history
- Review the 7-day calorie balance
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

### Activities

- Add activities and their calorie burn manually
- Review activity entries by date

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
   - Emulator

---

## First Start

1. Launch the app.  
2. Set your daily calorie goal.  
3. Add foods:
   - Scan barcodes  
   - Create custom items  
4. Add consumed items to the daily list.
5. Add activities if needed.
6. View:
   - Calories consumed  
   - Calories burned  
   - Remaining balance  
7. Browse the date-based history and 7-day balance.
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
