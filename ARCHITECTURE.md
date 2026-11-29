# Architecture

**Import.** Android's document picker grants access to one image. ImageDecoder applies orientation and color-space conversion. The working bitmap fits within 1920 pixels on the long edge and about 2.1 megapixels. A background worker stages images, thumbnail and field in a private directory and renames it into the collection after all writes succeed. A retained import task reconnects after activity rotation.

**Analyze.** DeepLab v3 runs once on 257 × 257 normalized RGB input through LiteRT. At each output pixel the strongest foreground score competes with the background score. The subject centroid suggests the framing. Foreground neighborhoods suppress deformation near recognized objects. A vote over local colors and vertical position suggests water, sky or vegetation for remaining vertices. These material labels are heuristics. Confident blue walls and painted objects can be misidentified. Each motion channel has a switch.

**Finish.** Bounded exposure adjustment, low-amplitude smoothing and local sharpening produce a second texture. The strength slider blends the two finishes. Processing preserves resolution up to the working cap. Generative restoration, learned super-resolution and learned depth are future work.

**Render.** The editor and WallpaperService both use Picture. Android's GPU-backed Canvas draws a 40 × 40 bitmap mesh. Multiple sinusoidal fields advance on monotonic time with no playlist or restart boundary. Subject and border vertices remain fixed. An independent low-amplitude lighting effect can animate scenes with little eligible geometry. No model runs in the frame callback. Rendering targets approximately 30 fps, 15 in economy mode and 10 during power saving or thermal stress. The engine releases callbacks on visibility and surface loss.

**Persist and apply.** Private files hold image derivatives and the motion field. Per-scene preferences hold controls. A separate candidate ID allows the system preview to show an edit while the active service retains its selected scene. A successful system activity result commits the selection. The platform owns destination support.

## Model and assets

DeepLab v3, model checksum `9711334db2b01d5894feb8ed0f5cb3e97d125b8d229f8d8692f625801818f5ef`, and the reference image/mask come from the TensorFlow Lite Support vision test data. The model carries its 21-class Pascal VOC label map. The upstream Apache 2.0 license accompanies the repository in MODEL-LICENSE.txt. LiteRT is distributed by Google. Alpine lake is an original procedural illustration included with Stillwater.

[Upstream files at the pinned revision](https://github.com/tensorflow/tflite-support/tree/5b56ec4d1479d3330d4f18f9a647d4c21d375d00/tensorflow_lite_support/cc/test/testdata/task/vision)
