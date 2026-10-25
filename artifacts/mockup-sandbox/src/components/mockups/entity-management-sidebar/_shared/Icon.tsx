export function Icon({ name, size }: { name: string; size?: number }) {
  return <span className="mi" aria-hidden="true" style={size ? { fontSize: size } : undefined}>{name}</span>;
}
