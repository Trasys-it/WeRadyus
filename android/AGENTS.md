# WeRadyus development rules

- Treat Android Auto as part of every user-visible update, as explicitly requested by the owner. Implement the compatible car behavior in the same release and document its scope.
- Prefer the shared RadioService/PodcastPlayback backend for playback changes so phone and Android Auto do not drift apart.
- Adapt controls to Android Auto's supported interface. Do not promise identical screen layouts or unsupported video/drag interfaces. Shared favorites and ordering must remain consistent across phone and car.
- Preserve the existing release's features and data, original application ID and signing identity. Increment versionCode for each delivered APK.
- Report Android Auto/device testing limits accurately; compilation and JVM tests alone do not establish successful operation on a head unit.

- From 0.188, podcast audio downloads are explicitly authorized. Preserve original publisher quality/format without claiming upsampling to HQ. From 0.191, the owner explicitly requests restoring online podcast search and shared favorite channels in Android Auto. Keep Downloads as a separate strict offline branch: missing/deleted downloaded items must never fall back to streaming. Preserve the Android compatibility fixes in 0.190. Radio is unaffected.
