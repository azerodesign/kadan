# Snapshot 4 implementation notes

## Knote

The Room note body stays Markdown. No database migration or bulk rewrite runs when a note opens. RichDocument projects visible characters, styles and offset tables. Composer receives a styled TextFieldValue with visible selection and IME composition. It reconciles the edited interval with the source and maintains list prefixes. The toolbar can apply a style to a selection or latch it for typing. Undo and redo are session-local. Markdown mode provides access to source including unsupported syntax. The table editor writes pipe tables. This is a Markdown-backed visual editor, with no free-form HTML execution.

A 650 ms debounce reduces redundant writes and the lifecycle stop callback requests a flush. A process killed before persistence finishes can lose the most recent edit. Attachments stay separate from the body. Legacy filename and :half entries remain readable. Extended entries use :v2: with width, alignment and Base64 caption. Back up before testing, especially before returning to an older reader that lacks v2 layout support.

Imports keep original bytes in private storage, validate decodability and limit each new file to 64 MiB. Display uses downsampling, a 16 MiB LRU cache and fit scaling. Removing a reference leaves the original intact. Sharing remains explicit with the existing API limits and compressed public derivatives. Layout metadata is local. Complex Markdown appearance can differ in the web reader.

## Native motion and surfaces

The companion resolves versioned art through the local registry. Home and Focus supply contextual moods. A Compose effect runs only when resumed, visible and motion-enabled. A spring responds to mood changes and randomized idle intervals separate short gestures. Tilt and breathing transform the whole sprite. A short expression swap approximates a blink. There is no independent face or skeletal rig. Only calm and happy have reviewed cap anchors. Existing Lottie animations remain available.

Dynamic Island animates reveal, clipping, corner radius and opacity rather than resizing the window every frame. The overlay still needs Android permission. The emulator exercise records expanded and collapsed window bounds, package frame statistics and sampled process CPU and PSS. These include other package work and do not isolate GPU time. Check cutout, competing system overlays and reduced motion on hardware.

The Silver palette keeps neutral surfaces and uses semantic accents for status. The 54 dp navigation bar uses 87.5% width with inset handling. No new account, sync, public profile, League, inventory or purchase routes are enabled.

See [processing instructions](../../tools/experience/README.md), [source and asset manifest](manifest.json) and [contact sheet](contact.webp).
