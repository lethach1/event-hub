import { CheckCircleFilled, CloseCircleFilled, ExclamationCircleFilled } from '@ant-design/icons'
import { Alert, Button, Input } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Html5Qrcode } from 'html5-qrcode'
import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { checkinApi } from '../../api/checkin'
import { NotFoundPage } from '../../components/NotFoundPage'
import { PageHeader } from '../../components/PageHeader'
import type { ApiError } from '../../types/api'
import { createRepeatFilter } from './repeatFilter'
import { scanTone, type ScanTone } from './scanTone'

const READER_ID = 'qr-reader'
const RESULT_MS = 3000
/** Mã phải rời khung hình chừng này thì camera mới nhận lại. */
const REPEAT_MS = 2000

interface ScanOutcome {
  tone: ScanTone
  message: string
  attendeeName?: string
  code?: string
}

const toneIcons: Record<ScanTone, React.ReactNode> = {
  success: <CheckCircleFilled />,
  warning: <ExclamationCircleFilled />,
  error: <CloseCircleFilled />,
}

export function CheckinScanPage() {
  const eventId = Number(useParams().eventId)
  if (!Number.isInteger(eventId) || eventId <= 0) return <NotFoundPage message="Không tìm thấy sự kiện này." />
  return <Scanner key={eventId} eventId={eventId} />
}

function Scanner({ eventId }: { eventId: number }) {
  const queryClient = useQueryClient()
  const [manual, setManual] = useState('')
  const [outcome, setOutcome] = useState<ScanOutcome | null>(null)
  /** Khóa từ lúc gửi mã đến khi khung quét mở lại, vì camera đọc cùng một mã nhiều lần mỗi giây. */
  const busy = useRef(false)
  const [repeats] = useState(() => createRepeatFilter(REPEAT_MS))

  const { data: events } = useQuery({ queryKey: ['checkin-events'], queryFn: checkinApi.events })
  const stats = useQuery({
    queryKey: ['checkin-stats', eventId],
    queryFn: () => checkinApi.stats(eventId),
    refetchInterval: 5000,
  })

  const { mutate, isPending } = useMutation({
    mutationFn: (value: string) => checkinApi.scan(eventId, value),
    onSuccess: (res) =>
      setOutcome({
        tone: scanTone(res.messageCode),
        message: res.message,
        attendeeName: res.attendeeName,
        code: res.code,
      }),
    onError: (e) => {
      const error = e as unknown as ApiError
      const ticket = error.data as { attendeeName?: string; code?: string } | null | undefined
      setOutcome({
        tone: scanTone(error.code),
        message: error.message,
        attendeeName: ticket?.attendeeName,
        code: ticket?.code,
      })
      // Không tới được máy chủ thì vé chưa được xử lý, phải quét lại được ngay.
      if (error.status == null || error.status >= 500) repeats.reset()
    },
    onSettled: () => {
      setManual('')
      queryClient.invalidateQueries({ queryKey: ['checkin-stats', eventId] })
    },
  })

  const submit = useCallback(
    (raw: string) => {
      const value = raw.trim()
      if (!value || busy.current) return
      busy.current = true
      mutate(value)
    },
    [mutate],
  )

  const onDecode = useCallback(
    (raw: string) => {
      if (!repeats.isRepeat(raw.trim(), Date.now())) submit(raw)
    },
    [repeats, submit],
  )

  const reopen = useCallback(() => {
    busy.current = false
    setOutcome(null)
  }, [])

  useEffect(() => {
    if (!outcome) return
    const timer = setTimeout(reopen, RESULT_MS)
    return () => clearTimeout(timer)
  }, [outcome, reopen])

  const cameraFailed = useCamera(onDecode)
  const title = events?.find((e) => e.id === eventId)?.title

  if ((stats.error as unknown as ApiError | null)?.status === 404) {
    return <NotFoundPage message="Không tìm thấy sự kiện này." />
  }

  return (
    <div className="scan-page">
      <PageHeader title="Check-in" subtitle={title} extra={<Link to="/check-in">Đổi sự kiện</Link>} />
      <div className="stat" style={{ marginBottom: 16 }} aria-live="polite">
        <span>Đã check-in / tổng vé hợp lệ</span>
        <strong>{stats.data ? `${stats.data.checkedIn} / ${stats.data.totalExpected}` : '—'}</strong>
      </div>

      <div className="scan-stage">
        <div id={READER_ID} />
        {cameraFailed ? (
          <Alert
            type="warning"
            showIcon
            style={{ margin: 16 }}
            title="Không mở được camera"
            description="Cấp quyền camera cho trang này rồi tải lại, hoặc nhập mã vé ở ô bên dưới."
          />
        ) : null}
        {outcome ? (
          <div className={`scan-result scan-${outcome.tone}`} role="alert">
            {toneIcons[outcome.tone]}
            <strong>{outcome.message}</strong>
            {outcome.attendeeName ? <span className="scan-name">{outcome.attendeeName}</span> : null}
            {outcome.code ? <span className="mono">{outcome.code}</span> : null}
            <Button onClick={reopen}>Quét vé tiếp theo</Button>
          </div>
        ) : null}
      </div>

      <form
        style={{ display: 'flex', gap: 8 }}
        onSubmit={(e) => {
          e.preventDefault()
          submit(manual)
        }}
      >
        <Input
          value={manual}
          aria-label="Mã vé"
          placeholder="Nhập mã vé"
          autoComplete="off"
          autoCapitalize="characters"
          onChange={(e) => setManual(e.target.value)}
        />
        <Button type="primary" htmlType="submit" loading={isPending} disabled={!manual.trim() || outcome != null}>
          {isPending ? 'Đang xử lý…' : 'Check-in'}
        </Button>
      </form>
    </div>
  )
}

/** Mở camera sau khi vào trang, trả về true nếu không mở được. */
function useCamera(onDecode: (text: string) => void): boolean {
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    let disposed = false
    const reader = new Html5Qrcode(READER_ID)
    // StrictMode gắn effect hai lần: chờ một nhịp để lần gắn bị hủy không kịp mở camera.
    const started = Promise.resolve().then(async () => {
      if (disposed) return
      try {
        await reader.start(
          { facingMode: 'environment' },
          { fps: 8, qrbox: { width: 240, height: 240 } },
          onDecode,
          undefined,
        )
        setFailed(false)
      } catch {
        if (!disposed) setFailed(true)
      }
    })
    return () => {
      disposed = true
      void started.then(() => (reader.isScanning ? reader.stop() : undefined)).catch(() => undefined)
    }
  }, [onDecode])

  return failed
}
