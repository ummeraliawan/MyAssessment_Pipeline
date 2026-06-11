Private Audio Transcription Pipeline

A professional-grade, privacy-focused Android application that transcribes audio into timestamped text segments using a 100% on-device engine.

Vision
The goal of this project was to build a robust transcription service pipeline that feels "professional" through its engineering logic and "vibrant" through its Material 3 design, while ensuring user data never leaves the device.

Technical Stack
•	Language: Kotlin
•	UI: Jetpack Compose (Material 3)
•	Architecture: MVVM + Clean Architecture
•	Navigation: Jetpack Navigation 3
•	Adaptive UI: Compose Material Adaptive (List-Detail)
•	Persistence: Room Database
•	Background Processing: Jetpack WorkManager
•	STT Engine: Vosk (On-device Machine Learning)
•	Audio Decoding: MediaCodec & MediaExtractor (Hardware accelerated)

Key Design Decisions

1. On-Device Inference (Privacy & Cost)

Decision: I prioritized a local Speech-to-Text (STT) engine over cloud APIs (like OpenAI or Google Cloud).
•	Why: This ensures zero API costs for the user and absolute privacy. Audio data is processed locally and never uploaded to a server.
•	Engineering Resilience: I developed a custom ModelLoader that handles nested model folders and automatically generates missing descriptor files (like uuid), making it "fail-safe" for various open-source models.

2. Professional Audio Decoding Pipeline

Decision: Implementation of a custom AudioDecoder using Android’s native hardware-accelerated APIs.
•	Why: STT engines require raw 16kHz Mono PCM data. However, users record in compressed formats like MP3 or M4A.
•	Implementation: My decoder demuxes any system-supported audio format and resamples it on-the-fly, ensuring the transcription engine receives perfect audio data without the user needing to manually convert files.

3. Resilient Background Processing

Decision: Using WorkManager to orchestrate the transcription pipeline.
•	Why: Transcription is a CPU-intensive, long-running task. WorkManager ensures that the task survives app closures, device restarts, and follows system constraints (like waiting for sufficient storage space).
•	Memory Management: Audio is processed in 4096-byte chunks, maintaining a constant, low memory footprint regardless of whether the audio file is 1 minute or 1 hour long.

4. Material 3 Adaptive UI

Decision: Adopting the ListDetailPaneScaffold for the core navigation.
•	Why: Modern Android development requires apps to look great on phones, foldables, and tablets.
•	Experience: The UI automatically transitions from a single list on phones to a dual-pane view on tablets, following the latest Material Design 3 guidelines for professional applications.

5. Persistent & Searchable History

Decision: A relational data model using Room.
•	Why: By separating Transcriptions (metadata) from Segments (timestamped text), I allow for easy navigation and future scalability (like full-text search or segment-specific playback).

Architecture Overview

1. UI Layer: Jetpack Compose views observing state from a TranscriptionViewModel.
2. Domain Layer: Business logic for formatting timestamps and handling file URIs.
3. Data Layer:
   •	AppDatabase: The single source of truth for transcription history.
   •	TranscriptionWorker: The engine room where decoding and STT inference happen.
   •	AudioDecoder: The hardware-bridge for audio format compatibility.

