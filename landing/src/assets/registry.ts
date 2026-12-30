/**
 * Centralized Background Scene Asset Registry for VakeelDesk (Chambers Noir theme).
 *
 * EXACT ORIGINAL STITCH LOCAL ASSET MAPPING (1376 x 768 PNGs):
 *   - Hero & Final CTA ........................... images/image_1.png
 *   - Chambers Walkthrough / Practice Scales / Demo images/image_2.png
 *   - Centralized Practice Intro / About ......... images/image_3.png
 *   - Manual Practice vs. Digital Clarity ........ images/image_4.png
 *   - Core Practice Modules / Practice Outcomes .. images/image_5.png
 *   - Workspace Preview / Case & Hearing / Onboard  images/image_6.png
 *   - Confidentiality & Security ................. images/image_7.png
 *   - Common Questions (FAQ) ..................... images/image_8.png
 *
 * STATUS: None of `images/image_1.png` – `images/image_8.png` exist in the current workspace
 * (`design/` contains only `node_93796244952740400.html` and `prompt.txt`, and all external
 * Stitch signed URLs redirect to Google Sign-In HTML). No new substitute images have been
 * generated. The paths below point to the previously present local preview JPEGs solely so
 * the frontend remains inspectable. When the original 1376×768 PNG files are uploaded into
 * `src/assets/images/`, update only the `src` values below — zero component edits needed.
 */

export type SceneAssetKey =
  | 'image_1_hero'
  | 'image_2_study'
  | 'image_3_library'
  | 'image_4_comparison'
  | 'image_5_desk'
  | 'image_6_corridor'
  | 'image_7_vault'
  | 'image_8_alcove';

export interface SceneAssetEntry {
  key: SceneAssetKey;
  /** Exact relative path requested from the original Stitch ZIP. */
  originalAssetPath: string;
  /** Active local image URL (temporary existing preview file until originals are uploaded). */
  src: string;
  /** Responsive object-position tuned per scene composition. */
  objectPositionClass: string;
  /** Tracking flag for handoff transparency. */
  status: 'original-missing-using-existing-local-preview' | 'updated-hero-approved-by-user-request';
  /** Sections referencing this scene slot. */
  usedIn: string[];
}

export const SCENE_ASSETS: Record<SceneAssetKey, SceneAssetEntry> = {
  image_1_hero: {
    key: 'image_1_hero',
    originalAssetPath: 'images/image_1.png',
    src: `${import.meta.env.BASE_URL}src/assets/images/vakeeldesk_hero_chambers_1798095767994.jpg`,
    objectPositionClass: 'object-[center_46%] md:object-center',
    status: 'updated-hero-approved-by-user-request',
    usedIn: ['Hero (#home)', 'Final CTA (#final-cta)'],
  },
  image_2_study: {
    key: 'image_2_study',
    originalAssetPath: 'images/image_2.png',
    src: `${import.meta.env.BASE_URL}src/assets/images/chambers_bookshelf_study_1798092545542.jpg`,
    objectPositionClass: 'object-[center_35%] lg:object-center',
    status: 'original-missing-using-existing-local-preview',
    usedIn: ['Chambers Walkthrough (§ 01)', 'Practice Scales (§ 07)', 'Schedule a Walkthrough (§ 12)'],
  },
  image_3_library: {
    key: 'image_3_library',
    originalAssetPath: 'images/image_3.png',
    src: `${import.meta.env.BASE_URL}src/assets/images/chambers_library_wide_1798092547452.jpg`,
    objectPositionClass: 'object-[center_40%] lg:object-center',
    status: 'original-missing-using-existing-local-preview',
    usedIn: ['Centralized Practice Management (§ 02)', 'About (§ 10)'],
  },
  image_4_comparison: {
    key: 'image_4_comparison',
    originalAssetPath: 'images/image_4.png',
    src: `${import.meta.env.BASE_URL}src/assets/images/chambers_writing_desk_1798092546068.jpg`,
    objectPositionClass: 'object-[60%_center] lg:object-center',
    status: 'original-missing-using-existing-local-preview',
    usedIn: ['Manual Practice vs. Digital Clarity (§ 03)'],
  },
  image_5_desk: {
    key: 'image_5_desk',
    originalAssetPath: 'images/image_5.png',
    src: `${import.meta.env.BASE_URL}src/assets/images/chambers_writing_desk_1798092546068.jpg`,
    objectPositionClass: 'object-[65%_center] lg:object-[70%_center]',
    status: 'original-missing-using-existing-local-preview',
    usedIn: ['Core Practice Modules (§ 04)', 'Practice Outcomes (§ 08)'],
  },
  image_6_corridor: {
    key: 'image_6_corridor',
    originalAssetPath: 'images/image_6.png',
    src: `${import.meta.env.BASE_URL}src/assets/images/chambers_corridor_depth_1798092546946.jpg`,
    objectPositionClass: 'object-center',
    status: 'original-missing-using-existing-local-preview',
    usedIn: [
      'Workspace Preview (§ 05)',
      'Case & Hearing Management (§ 05)',
      'Onboarding & Daily Rhythm (§ 06)',
    ],
  },
  image_7_vault: {
    key: 'image_7_vault',
    originalAssetPath: 'images/image_7.png',
    src: `${import.meta.env.BASE_URL}src/assets/images/chambers_archive_vault_1798092547574.jpg`,
    objectPositionClass: 'object-[35%_center] lg:object-center',
    status: 'original-missing-using-existing-local-preview',
    usedIn: ['Confidentiality & Security (§ 09)'],
  },
  image_8_alcove: {
    key: 'image_8_alcove',
    originalAssetPath: 'images/image_8.png',
    src: `${import.meta.env.BASE_URL}src/assets/images/chambers_bookshelf_study_1798092545542.jpg`,
    objectPositionClass: 'object-[center_25%] lg:object-center',
    status: 'original-missing-using-existing-local-preview',
    usedIn: ['Common Questions (§ 11)'],
  },
};

export interface HeroReelSlide {
  id: string;
  assetKey: SceneAssetKey;
  label: string;
  /** Distinct gentle Ken Burns drift variant per slide */
  motionClass: 'vd-reel-drift-a' | 'vd-reel-drift-b' | 'vd-reel-drift-c' | 'vd-reel-drift-d';
  objectPositionClass?: string;
}

/** Curated calm multi-image sequence for the production-grade hero background reel. */
export const HERO_REEL_SLIDES: HeroReelSlide[] = [
  {
    id: 'chambers',
    assetKey: 'image_1_hero',
    label: 'Chambers',
    motionClass: 'vd-reel-drift-a',
  },
  {
    id: 'library',
    assetKey: 'image_2_study',
    label: 'Library',
    motionClass: 'vd-reel-drift-b',
  },
  {
    id: 'briefs',
    assetKey: 'image_5_desk',
    label: 'Briefs',
    motionClass: 'vd-reel-drift-c',
    objectPositionClass: 'object-center',
  },
  {
    id: 'corridor',
    assetKey: 'image_6_corridor',
    label: 'Corridor',
    motionClass: 'vd-reel-drift-a',
  },
  {
    id: 'archive',
    assetKey: 'image_7_vault',
    label: 'Archive',
    motionClass: 'vd-reel-drift-d',
    objectPositionClass: 'object-center',
  },
];
