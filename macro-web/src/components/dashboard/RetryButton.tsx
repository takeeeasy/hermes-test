type RetryButtonProps = {
  onClick: () => void;
};

export default function RetryButton({ onClick }: RetryButtonProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="mt-2 rounded-lg border border-red-200 bg-white px-4 py-2 text-sm font-medium text-red-700 transition-colors hover:bg-red-100"
    >
      다시 시도
    </button>
  );
}
