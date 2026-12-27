# SpeakX live voice checks

The API 35 instrumentation tests run against the real Firebase project. They never count the turn-based speech endpoint as direct Live success. The synthetic question uses a generated voice. The audio test uses a quiet 440 Hz tone and does not persist microphone samples.

## Interpreting the checks

* appAttestation requests a token from the configured provider. Release tests require legitimate Android attestation. CI can use a registered, temporary FIREBASE_APPCHECK_DEBUG_TOKEN Actions secret with the debug variant only. Delete the registration and secret after the run.
* audioHardware opens the same input source, rate and channel layout as the tutor. It checks recording and playback twice, measuring the playback head and buffer starvation before and after the tone drains. The emulator cannot establish room echo, physical mic quality, speaker loudness or Bluetooth behaviour.
* spokenWebSocket requires a real Gemini Live session, multiple PCM chunks, a partial transcript containing the expected word and a model transcript.
* appWebSocket drives VoiceController without the fallback callback. A passing run must connect, start playback, mute, resume and disconnect.

## Initial findings

The Android registration has a Fraud Defense provider and AI Logic requires App Check. The original release left the site identifier blank. The provider now receives the registered public site identifier. The production provider could not attest the GitHub emulator in [this run](https://github.com/pankj2726/SpeakX/actions/runs/52059082154). Its two microphone capture cycles took 1516 and 1505 ms for 24000 mono samples at 16 kHz. Playback took 982 and 1034 ms per 24000 frames at 24 kHz with no underruns observed before the last write returned. One underrun per cycle was counted by the end of the drain. Both direct connections failed at handshake.
