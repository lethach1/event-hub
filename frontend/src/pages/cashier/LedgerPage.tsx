import { Button, DatePicker, Select, Space, Table, Typography } from 'antd'
import { useQuery } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router-dom'
import { ledgerApi } from '../../api/ledger'
import { PageHeader } from '../../components/PageHeader'
import { MoneyText } from '../../components/MoneyText'
import { dayjs, formatDateTime, toIso } from '../../utils/datetime'
import { formatNumber } from '../../utils/format'
import type { LedgerItem } from '../../types/cashier'

export function LedgerPage() {
  const [params, setParams] = useSearchParams()
  const type = params.get('type') || 'ALL'
  const page = Number(params.get('page') || '0')
  const from = params.get('from') || undefined
  const to = params.get('to') || undefined

  const { data, isLoading } = useQuery({
    queryKey: ['ledger', type, from, to, page],
    queryFn: () => ledgerApi.list({ type, from, to, page, size: 20 }),
  })

  const items = data?.items ?? []
  const totalPt = items.filter((i) => i.voucherType === 'PT').reduce((s, i) => s + (i.amount || 0), 0)
  const totalRefund = items.filter((i) => i.voucherType === 'PC').reduce((s, i) => s + (i.refundAmount || 0), 0)
  const totalPenalty = items.filter((i) => i.voucherType === 'PC').reduce((s, i) => s + (i.penaltyAmount || 0), 0)

  return (
    <div>
      <PageHeader title="Sổ thu chi" />
      <Space wrap style={{ marginBottom: 16 }}>
        <Select
          value={type}
          style={{ width: 140 }}
          options={[
            { value: 'ALL', label: 'Tất cả' },
            { value: 'PT', label: 'Phiếu thu' },
            { value: 'PC', label: 'Phiếu chi' },
          ]}
          onChange={(v) => {
            const next = new URLSearchParams(params)
            next.set('type', v)
            next.set('page', '0')
            setParams(next)
          }}
        />
        <DatePicker.RangePicker
          showTime
          value={from && to ? [dayjs(from), dayjs(to)] : null}
          onChange={(range) => {
            const next = new URLSearchParams(params)
            if (!range?.[0] || !range?.[1]) {
              next.delete('from')
              next.delete('to')
            } else {
              next.set('from', toIso(range[0])!)
              next.set('to', toIso(range[1])!)
            }
            next.set('page', '0')
            setParams(next)
          }}
        />
      </Space>
      <Table<LedgerItem>
        rowKey="voucherCode"
        loading={isLoading}
        dataSource={items}
        pagination={{
          current: page + 1,
          pageSize: 20,
          total: data?.totalElements,
          onChange: (p) => {
            const next = new URLSearchParams(params)
            next.set('page', String(p - 1))
            setParams(next)
          },
        }}
        columns={[
          { title: 'Loại', dataIndex: 'voucherType' },
          { title: 'Mã phiếu', dataIndex: 'voucherCode' },
          { title: 'Mã ĐK', dataIndex: 'registrationCode' },
          { title: 'Số tiền', dataIndex: 'amount', render: (v: number) => <MoneyText value={v} /> },
          { title: 'Hoàn', dataIndex: 'refundAmount', render: (v: number) => <MoneyText value={v} /> },
          { title: 'Phạt', dataIndex: 'penaltyAmount', render: (v: number) => <MoneyText value={v} /> },
          { title: 'PT', dataIndex: 'method' },
          { title: 'Thời gian', dataIndex: 'createdAt', render: (v) => formatDateTime(v) },
          {
            title: '',
            render: (_, row) => (
              <Link to={`/so-thu-chi/${row.voucherCode}`}>
                <Button type="link">Chi tiết</Button>
              </Link>
            ),
          },
        ]}
        footer={() => (
          <Typography.Text>
            Trang này · Thu: {formatNumber(totalPt)}đ · Hoàn: {formatNumber(totalRefund)}đ · Phạt:{' '}
            {formatNumber(totalPenalty)}đ · Số dư ước tính: {formatNumber(totalPt - totalRefund)}đ
          </Typography.Text>
        )}
      />
    </div>
  )
}
