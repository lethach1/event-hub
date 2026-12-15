import { Alert, Button, Card, Input, Space, Statistic, Typography } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useRef, useState } from 'react'
import { useParams } from 'react-router-dom'
import { Html5Qrcode } from 'html5-qrcode'
import { checkinApi } from '../../api/checkin'
import { PageHeader } from '../../components/PageHeader'
import { showApiError } from '../../utils/error'
import type { ScanResult } from '../../types/checkin'

function resultTone(code?: string): 'success' | 'warning' | 'error' | 'info' {
  if (code === 'MSG-30') return 'success'
  if (code === 'MSG-31') return 'warning'
  if (code?.startsWith('MSG-3')) return 'error'
  return 'info'
}

export function CheckinScanPage() {
  const { eventId = '' } = useParams()
  const id = Number(eventId)
  const qc = useQueryClient()
  const [manual, setManual] = useState('')
  const [last, setLast] = useState<ScanResult | null>(null)
  const scannerRef = useRef<Html5Qrcode | null>(null)
  const boxId = 'qr-reader'

  const { data: stats } = useQuery({
    queryKey: ['checkin-stats', id],
    queryFn: () => checkinApi.stats(id),
    enabled: Number.isFinite(id),
    refetchInterval: 5000,
  })

  const scanMut = useMutation({
    mutationFn: (value: string) => checkinApi.scan(id, value.trim()),
    onSuccess: (res) => {
      setLast(res)
      qc.invalidateQueries({ queryKey: ['checkin-stats', id] })
      setTimeout(() => setLast(null), 3000)
    },
    onError: (err) => {
      const e = err as { code?: string; message?: string }
      setLast({ messageCode: e.code || 'ERR', message: e.message || 'Lỗi quét' })
      setTimeout(() => setLast(null), 3000)
      showApiError(err)
    },
  })

  useEffect(() => {
    let cancelled = false
    const start = async () => {
      try {
        const scanner = new Html5Qrcode(boxId)
        scannerRef.current = scanner
        await scanner.start(
          { facingMode: 'environment' },
          { fps: 8, qrbox: { width: 240, height: 240 } },
          (decoded) => {
            if (!scanMut.isPending) scanMut.mutate(decoded)
          },
          () => undefined,
        )
      } catch {
        // camera optional — manual input still works
      }
    }
    if (!cancelled) void start()
    return () => {
      cancelled = true
      const s = scannerRef.current
      scannerRef.current = null
      if (s?.isScanning) {
        void s.stop().catch(() => undefined)
      }
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id])

  return (
    <div style={{ maxWidth: 480, margin: '0 auto' }}>
      <PageHeader title="Quét QR check-in" />
      <Space style={{ width: '100%', marginBottom: 16 }} size="large">
        <Statistic title="Đã check-in" value={stats?.checkedIn ?? 0} />
        <Statistic title="Dự kiến" value={stats?.totalExpected ?? 0} />
      </Space>

      <Card style={{ marginBottom: 16 }}>
        <div id={boxId} style={{ width: '100%' }} />
        <Typography.Paragraph type="secondary" style={{ marginTop: 8 }}>
          Nếu camera không mở được, nhập mã thủ công bên dưới.
        </Typography.Paragraph>
      </Card>

      <Space.Compact style={{ width: '100%', marginBottom: 16 }}>
        <Input
          value={manual}
          placeholder="Nhập mã vé / QR token"
          onChange={(e) => setManual(e.target.value)}
          onPressEnter={() => manual.trim() && scanMut.mutate(manual)}
        />
        <Button type="primary" loading={scanMut.isPending} onClick={() => manual.trim() && scanMut.mutate(manual)}>
          Check-in
        </Button>
      </Space.Compact>

      {last ? (
        <Alert
          showIcon
          type={resultTone(last.messageCode)}
          message={last.message}
          description={
            <div>
              <div>{last.attendeeName}</div>
              <div>{last.code}</div>
              <div>{last.messageCode}</div>
            </div>
          }
          style={{ fontSize: 18 }}
        />
      ) : null}
    </div>
  )
}
