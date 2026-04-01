export function getErrorMessage(
  err: unknown,
  fallback = '오류가 발생했습니다. 다시 시도해주세요.',
): string {
  const message = (err as any)?.response?.data?.message;
  return message ?? fallback;
}
