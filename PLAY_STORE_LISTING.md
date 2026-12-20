# Google Play Store listing

## App name (max 30)
Arrovexa: Arrow Tap Puzzle

## Short description (max 80)
Tap arrows in the right order and clear the board. 1,000+ relaxing logic puzzles.

## Full description (max 4,000)
**Tap Smart. Think Ahead. Clear Every Arrow.**

Arrovexa is a calm, clever logic puzzle. Every board is packed with arrows — straight, bent, zigzag and winding. Tap an arrow and it glides out along its own path… but only if nothing stands in front of its head. Choose the right order, open up space, and clear every arrow to win.

**Why you'll love it**
• 1,000+ hand-crafted and generated levels, from gentle starters to Grandmaster boards with 180 arrows
• Every single level is checked by a solver — there is always a solution
• Beautiful silhouette puzzles: hearts, stars, butterflies, rockets, cats and more
• Smooth, satisfying snake-like arrow animations
• Pinch to zoom and drag to explore large boards
• Plays completely offline — perfect for travel

**Five ways to play**
• Classic — progress through 40 chapters with three hearts per level
• Daily Challenge — a fresh puzzle every day, streaks and monthly trophies
• Relax — unlimited lives and free hints, zero pressure
• Expert — huge winding boards and just one hint
• Endless — puzzles that keep getting harder; beat your best run

**Make it yours**
• 10 themes including Midnight, Ocean, Neon, Golden and Galaxy
• Dark mode, arrow colours, reduced motion and guide lines
• Earn coins, collect 34 achievements and claim daily login rewards
• Play in English, Español, Français or Kiswahili

Stuck? Use a hint and a safe arrow glows gold. Made a mistake? Undo it.

Download Arrovexa and see how far clear thinking can take you.

## Category and tags
- Category: **Puzzle**
- Tags: Logic, Brain games, Casual, Offline, Relaxing

## Release notes — 1.0.0
Welcome to Arrovexa! 1,000+ solver-verified arrow puzzles, five game modes, daily challenges, 10 themes and 34 achievements. Plays offline.

## Graphics
| Asset | File |
|---|---|
| App icon 512×512 | `branding/play_store_icon_512.png` |
| Feature graphic 1024×500 | `branding/feature_graphic_1024x500.png` |
| Phone screenshots (1080×1920, 9:16) | `branding/screenshots/store_01…08_*.png` — captured from the running app on an API 34 emulator by CI, then framed with captions |

The home screenshot is cropped so the (test) banner ad is not shown. Re-capture after visual changes (TESTING.md).
Tablet screenshots are not produced yet; capture them from a 10" emulator if you want a tablet listing.

## Content rating (IARC questionnaire)
No violence, no user-generated content, no communication between users, no gambling (no real-money items;
coins cannot be bought). Expected rating: Everyone / PEGI 3. Answer **Yes** to "Contains ads".

## Data safety form (guidance)
Based on the Google Mobile Ads SDK and UMP SDK as integrated; verify against Google's current SDK disclosures.

| Question | Answer |
|---|---|
| Does the app collect or share user data? | **Yes** (through the Google Mobile Ads SDK) |
| Data types | **Device or other IDs** (advertising ID); **App info and performance** (crash logs/diagnostics collected by the ads SDK); **App activity** (ad interactions); **Approximate location** (derived from IP by the ads SDK) |
| Purposes | Advertising or marketing; Analytics (ads measurement); Fraud prevention, security and compliance |
| Shared with third parties? | Yes — Google (ads) |
| Is data processed ephemerally? | No |
| Is collection required? | Required for ad-supported play; personalisation follows the consent choice |
| Encrypted in transit? | Yes (the SDK uses HTTPS) |
| Can users request deletion? | Game data: yes, via Settings → Reset progress or uninstall. Ad data: through Google's controls / resetting the advertising ID |
| Account creation | None |

Game progress itself never leaves the device.

## Other declarations
- **Ads**: Yes, contains ads.
- **Advertising ID**: Yes — used for advertising (the manifest declares `AD_ID`).
- **Target audience**: 13+ recommended unless you configure child-directed ad settings (see ADMOB_SETUP.md).
- **Privacy policy URL**: host `PRIVACY_POLICY.md` (as a web page) on your website and paste the link.
