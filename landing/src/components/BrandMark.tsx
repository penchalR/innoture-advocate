/**
 * Crisp geometric VakeelDesk emblem (vector SVG, zero bitmap blur).
 * Sharp 2px legal seal framing an architectural monogram "V".
 */
export function BrandMark({ size = 32 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 36 36"
      fill="none"
      aria-hidden="true"
      className="shrink-0"
    >
      <rect
        x="0.75"
        y="0.75"
        width="34.5"
        height="34.5"
        rx="2"
        fill="#141B19"
        stroke="#C8A97E"
        strokeWidth="1.25"
      />
      <path
        d="M10.5 10.5H13.4L18 22.8L22.6 10.5H25.5L19.4 26H16.6L10.5 10.5Z"
        fill="#C8A97E"
      />
      <line x1="12" y1="29" x2="24" y2="29" stroke="#C8A97E" strokeOpacity="0.45" strokeWidth="1" />
    </svg>
  );
}
