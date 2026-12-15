import { useState, type ReactNode } from 'react';
import { cn } from '../utils/cn';

interface OptimizedImageProps {
  src?: string | null;
  alt: string;
  className?: string;
  fallback?: ReactNode;
}

export function OptimizedImage({
  src,
  alt,
  className,
  fallback,
}: OptimizedImageProps) {
  const [failed, setFailed] = useState(false);

  if (!src || failed) {
    return <>{fallback ?? null}</>;
  }

  return (
    <img
      src={src}
      alt={alt}
      loading="lazy"
      decoding="async"
      onError={() => setFailed(true)}
      className={cn(className)}
    />
  );
}
