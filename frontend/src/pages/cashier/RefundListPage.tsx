import { Button, Input, Table } from 'antd'
import { useQuery } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router-dom'
import { cashierApi } from '../../api/cashier'
import { PageHeader } from '../../components/PageHeader'
import { RegistrationStatusTag } from '../../components/StatusTag'
import { MoneyText } from '../../components/MoneyText'
import { formatDateTime } from '../../utils/datetime'
import type { RegistrationStatus } from '../../types/enums'
import type { CashierRegistration } from '../../types/cashier'

export function RefundListPage() {
  const [params, setParams] = useSearchParams()
  const q = params.get('q') || undefined
  const page = Number(params.get('page') || '0')

  const { data, isLoading } = useQuery({
    queryKey: ['cashier-refunds', q, page],
    queryFn: () => cashierApi.refunds({ q, page, size: 20 }),
  })

  return (
    <div>
      <PageHeader title="Chờ hoàn tiền" />
      <Input.Search
        defaultValue={q}
        allowClear
        placeholder="Tìm kiếm"
        onSearch={(value) => setParams({ q: value || '', page: '0' })}
        style={{ maxWidth: 360, marginBottom: 16 }}
      />
      <Table<CashierRegistration>
        rowKey="code"
        loading={isLoading}
        dataSource={data?.items}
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
          { title: 'Đăng ký lúc', dataIndex: 'registeredAt', render: (v) => formatDateTime(v) },
          {
            title: '',
            render: (_, row) => (
              <Link to={`/thu-ngan/hoan-tien/${row.code}`}>
                <Button type="primary" size="small">
                  Xử lý
                </Button>
              </Link>
            ),
          },
        ]}
      />
    </div>
  )
}
