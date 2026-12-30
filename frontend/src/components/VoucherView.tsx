import { Button, Descriptions } from 'antd'
import type { ReactNode } from 'react'
import { useOrganization } from '../utils/useOrganization'
import type { LedgerItem } from '../types/cashier'
import { formatDateTime } from '../utils/datetime'
import { paymentMethodLabels, voucherTypeLabels } from '../utils/labels'
import { MoneyText } from './MoneyText'
import { PageHeader } from './PageHeader'

/** Phiếu thu hoặc phiếu chi, dùng cho cả màn hình xem và bản in. */
export function VoucherView({ voucher, actions }: { voucher: LedgerItem; actions?: ReactNode }) {
  const org = useOrganization()
  const payout = voucher.voucherType === 'PC'
  const mono = (value?: string | null) => <span className="mono">{value || '—'}</span>

  return (
    <>
      <PageHeader
        title={`${voucherTypeLabels[voucher.voucherType]} ${voucher.voucherCode}`}
        subtitle={org?.name ? `${org.name}${org.address ? ` · ${org.address}` : ''}` : undefined}
        extra={
          <div className="no-print" style={{ display: 'flex', gap: 8 }}>
            <Button onClick={() => window.print()}>In phiếu</Button>
            {actions}
          </div>
        }
      />
      <div className="panel">
        <Descriptions
          column={1}
          size="small"
          items={[
            { key: 'time', label: 'Thời điểm lập', children: formatDateTime(voucher.createdAt) },
            { key: 'by', label: 'Người lập', children: voucher.createdByName || '—' },
            { key: 'reg', label: 'Mã đăng ký', children: mono(voucher.registrationCode) },
            { key: 'attendee', label: 'Người tham gia', children: voucher.attendeeName || '—' },
            { key: 'event', label: 'Sự kiện', children: voucher.eventTitle || '—' },
            ...(payout
              ? [
                  { key: 'receipt', label: 'Phiếu thu gốc', children: mono(voucher.receiptCode) },
                  { key: 'received', label: 'Số đã thu', children: <MoneyText value={voucher.amount} /> },
                  { key: 'penalty', label: 'Tiền phạt', children: <MoneyText value={voucher.penaltyAmount} /> },
                  ...(voucher.penaltyReason
                    ? [{ key: 'reason', label: 'Lý do phạt', children: voucher.penaltyReason }]
                    : []),
                  {
                    key: 'refund',
                    label: 'Thực hoàn',
                    children: (
                      <strong>
                        <MoneyText value={voucher.refundAmount} />
                      </strong>
                    ),
                  },
                ]
              : [
                  {
                    key: 'amount',
                    label: 'Số tiền thu',
                    children: (
                      <strong>
                        <MoneyText value={voucher.amount} />
                      </strong>
                    ),
                  },
                ]),
            { key: 'method', label: 'Hình thức', children: paymentMethodLabels[voucher.method] },
            { key: 'ref', label: 'Mã giao dịch', children: voucher.transactionRef || '—' },
            ...(voucher.note ? [{ key: 'note', label: 'Ghi chú', children: voucher.note }] : []),
            ...(voucher.adjustmentNote
              ? [
                  {
                    key: 'adjustment',
                    label: 'Ghi chú điều chỉnh',
                    children: `${voucher.adjustmentNote}${
                      voucher.adjustedByName
                        ? ` (${voucher.adjustedByName}, ${formatDateTime(voucher.adjustedAt)})`
                        : ''
                    }`,
                  },
                ]
              : []),
          ]}
        />
      </div>
    </>
  )
}
