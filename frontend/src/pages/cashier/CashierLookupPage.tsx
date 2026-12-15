import { Button, Input, Table, Tag } from 'antd'
import { useQuery } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router-dom'
import { cashierApi } from '../../api/cashier'
import { PageHeader } from '../../components/PageHeader'
import { RegistrationStatusTag } from '../../components/StatusTag'
import { MoneyText } from '../../components/MoneyText'
import { formatDateTime, hoursUntil } from '../../utils/datetime'
import type { RegistrationStatus } from '../../types/enums'
import type { CashierRegistration } from '../../types/cashier'

export function CashierLookupPage() {
  const [params, setParams] = useSearchParams()
  const q = params.get('q') || undefined
  const page = Number(params.get('page') || '0')

  const { data, isLoading } = useQuery({
    queryKey: ['cashier-registrations', q, page],
    queryFn: () => cashierApi.registrations({ q, page, size: 20 }),
  })

  return (
    <div>
      <PageHeader title="Tra cứu đăng ký / chờ thu" />
      <Input.Search
        defaultValue={q}
        placeholder="Mã vé / email / SĐT / tên"
        allowClear
        onSearch={(value) => setParams({ q: value || '', page: '0' })}
        style={{ maxWidth: 360, marginBottom: 16 }}
      />
      <Table<CashierRegistration>
        rowKey="code"
        loading={isLoading}
        dataSource={data?.items}
        rowClassName={(row) => {
          const h = hoursUntil(row.holdExpiresAt)
          return h != null && h < 6 && h >= 0 ? 'cashier-urgent' : ''
        }}
        pagination={{
          current: page + 1,
          pageSize: 20,
          total: data?.totalElements,
          onChange: (p) => setParams({ q: q || '', page: String(p - 1) }),
        }}
        columns={[
          { title: 'Mã', dataIndex: 'code' },
          { title: 'Người tham dự', dataIndex: 'attendeeName' },
          { title: 'Sự kiện', dataIndex: 'eventTitle' },
          {
            title: 'Trạng thái',
            dataIndex: 'status',
            render: (s: RegistrationStatus) => <RegistrationStatusTag status={s} />,
          },
          { title: 'Số tiền', dataIndex: 'amountDue', render: (v: number) => <MoneyText value={v} /> },
          {
            title: 'Hết hạn giữ',
            dataIndex: 'holdExpiresAt',
            render: (v: string, row) => {
              const h = hoursUntil(v)
              return (
                <span>
                  {formatDateTime(v)}{' '}
                  {h != null && h < 6 && h >= 0 ? <Tag color="red">&lt;6h</Tag> : null}
                  {row.status === 'PENDING_PAYMENT' ? null : null}
                </span>
              )
            },
          },
          {
            title: '',
            render: (_, row) =>
              row.status === 'PENDING_PAYMENT' ? (
                <Link to={`/thu-ngan/thu/${row.code}`}>
                  <Button type="primary" size="small">
                    Thu tiền
                  </Button>
                </Link>
              ) : null,
          },
        ]}
      />
      <style>{`.cashier-urgent td { background: #fff7e6 !important; }`}</style>
    </div>
  )
}
