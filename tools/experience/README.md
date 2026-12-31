# Kadan Experience Kit v1

Use the [owner sheets](https://drive.google.com/drive/folders/1WRaFpfVJ_QHn7F_GXQyAfKi_GI7KaaJQ) only for Kadan. Verify the eight SHA-256 hashes in [manifest.json](../../docs/snapshot-324-4/manifest.json) before extraction. This recipe is specific to that artwork. Never assign old semantic IDs to new sheet contents by position.

Run from the repository root in an isolated environment. The reviewed export used Pillow 13.0.0, NumPy 2.6.0 and opencv-python-headless 5.1.0.95.

```sh
python tools/experience/extract.py /tmp/kadan-experience-kit /tmp/kit-review
cmp docs/snapshot-324-4/manifest.json /tmp/kit-review/manifest.json
python tools/experience/verify.py --masters /tmp/kit-review
python tools/experience/verify.py --apk /path/to/signed.apk
```

The extractor decodes PNGs, measures alpha, segments connected objects, joins detached parts using reviewed coordinates and orders each visual row by centroid. Row counts validate the result. Boxes are source pixel bounds. Square RGBA masters have transparent margins. Portrait card exports retain original proportions. Only the eleven explicitly selected WebPs can be copied to Android with the optional `--app app/src/main/res/drawable-nodpi` argument.

Inspect contact.webp and individual edges on black and white after any source change. Verify anchors by switching moods in Pusat Uji Fitur. Treat a missing fallback as omission. Keep the stamped pose sheet out of extraction and use clean stickers instead. Do not register the crystal as Sparks or the blue gem as a final XP token. Unreviewed mounts must not be displayed.
