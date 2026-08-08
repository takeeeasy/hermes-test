import RetryButton from "./RetryButton";

type ErrorMessageProps = {
  title?: string;
  message: string;
  onRetry?: () => void;
};

export default function ErrorMessage({
  title = "데이터를 불러오지 못했습니다",
  message,
  onRetry,
}: ErrorMessageProps) {
  return (
    <div className="flex flex-col items-center gap-2 rounded-xl border border-red-200 bg-red-50 px-6 py-10 text-center">
      <span className="text-3xl" aria-hidden="true">
        ⚠️
      </span>
      <h3 className="text-base font-semibold text-red-800">{title}</h3>
      <p className="text-sm text-red-600">{message}</p>
      {onRetry && <RetryButton onClick={onRetry} />}
    </div>
  );
}
