# Voice and reading improvement plan

## Findings and approach

Research used the repository audit and [Firebase Live configuration](https://firebase.google.com/docs/ai-logic/live-api/configuration) and [Gemini Live guidance](https://ai.google.dev/gemini-api/docs/live-api/best-practices). Voice names select a sound, while system instructions define teaching behavior. Live availability depends on model support, project access and App Check. Client-visible keys cannot be treated as secrets. Firebase client identifiers and server credentials have different security roles.

The current app is 1.0.22. Preserve newer changes while implementing the requested improvements. No release will be created.

## Work sequence

1. Unify tutor instructions for all four voice choices. Ask for the learner's topic, avoid invented context and refuse unrelated requests politely. Remove persona and gender labels from voice selection.
2. Remove direct client secret use. Prefer supported Firebase AI live configuration, report connection failures clearly and retain authenticated fallback where available. Verify model access on a real device.
3. Show captions only during speech. Display microphone activity only when detected, animate the tutor avatar while speaking and respect reduced motion. Simplify pause and call controls.
4. Replace feed category chips with search and a Search action. Use Read and Learn as the subtitle. Prefer article-specific covers and provide stable varied fallbacks.
5. Provide a first-use reading guide, reader toolbar with browser, listen and save actions, and an in-app Continue Reading view. Respect publisher access controls and provide clear loading and failure states.
6. Run unit tests and build checks. Document device, network and publisher limitations. Keep changes in source without publishing a release.

## Implementation status

The source now shares a single tutor instruction across four voice selections. Client-side direct Gemini key requests were removed. Live and speech models were updated using the [Firebase supported model list](https://firebase.google.com/docs/ai-logic/models), which lists the older 2.5 native audio model shutdown. Live tries the documented Developer API models in sequence.

Firebase app configuration identifiers remain in the Android client by design. Restrict the Android API key in Google Cloud and verify App Check enforcement. Server Gemini credentials must remain server-side. No cloud configuration or deployment was changed.

The feed uses article-specific or varied fallback covers. The reader retains the first-use guide and offers listening, saving, browser access and in-app continuation. Some publishers require JavaScript, authentication or a subscription. The restricted in-app WebView cannot guarantee every full article will render.

Voice availability, accent, guardrail behavior and microphone visuals require a real-device session against the configured project. Prompt instructions alone cannot guarantee perfect scope enforcement. Add adversarial evaluation and server-side checks before broad rollout.

Verification passed: Android unit tests, debug assembly, 29 backend and token tests, and git diff checks. No release was created.
