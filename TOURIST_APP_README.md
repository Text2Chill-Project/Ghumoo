# Ghumoo - Tourist Places App

A Kotlin Multiplatform app that helps users discover tourist places near any location using OpenStreetMap data.

## Features

- **Location Search**: Enter coordinates or select from quick locations
- **Tourist Places Discovery**: Fetches nearby attractions, restaurants, parks, and historic sites
- **Interactive Map**: 
  - Android: Uses OSMDroid for OpenStreetMap integration
  - iOS: Uses native Maps integration
- **Distance Calculation**: Shows distance from selected location to each tourist place
- **External Links**: Click on places to open Google search or Apple Maps

## Architecture

- **MVVM Pattern**: Clean separation of concerns
- **Repository Pattern**: Data layer abstraction
- **Kotlin Multiplatform**: Shared business logic between Android and iOS

## Project Structure

```
composeApp/src/
├── commonMain/kotlin/org/kashi/ghumoo/
│   ├── data/
│   │   ├── model/Location.kt          # Data models
│   │   └── repository/TouristPlacesRepository.kt  # API calls
│   ├── presentation/
│   │   ├── viewmodel/TouristPlacesViewModel.kt    # MVVM ViewModel
│   │   └── screen/
│   │       ├── LocationSearchScreen.kt            # Location input
│   │       ├── MainScreen.kt                      # Main coordinator
│   │       └── MapScreen.kt                       # Expect declaration
│   └── util/UrlHandler.kt             # Platform URL handling
├── androidMain/kotlin/org/kashi/ghumoo/
│   ├── presentation/screen/MapScreen.android.kt   # OSMDroid implementation
│   └── util/
│       ├── UrlHandler.android.kt      # Android URL handling
│       └── LocationPermissionHandler.kt           # Location permissions
└── iosMain/kotlin/org/kashi/ghumoo/
    ├── presentation/screen/MapScreen.ios.kt       # iOS Maps implementation
    └── util/UrlHandler.ios.kt         # iOS URL handling
```

## Dependencies

- **Ktor**: HTTP client for API calls
- **Kotlinx Serialization**: JSON parsing
- **OSMDroid**: Android OpenStreetMap library
- **Compose Multiplatform**: UI framework

## API

Uses Overpass API to fetch OpenStreetMap data for tourist attractions, restaurants, parks, and historic sites.

## Build Instructions

### Android
```bash
./gradlew :composeApp:assembleDebug
```

### iOS
Open `iosApp` directory in Xcode and build from there.