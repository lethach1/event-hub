import { Button, Table, Tabs } from 'antd'
import { useQuery } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router-dom'
import { registrationsApi } from '../../api/registrations'
import { PageHeader } from '../../components/PageHeader'
import { RegistrationStatusTag } from '../../components/StatusTag'
import { MoneyText } from '../../components/MoneyText'
import { formatDateTime } from '../../utils/datetime'
import type { RegistrationStatus } from '../../types/enums'
import type { RegistrationListItem } from '../../types/registration'

const activeStatuses: RegistrationStatus[] = [
  'WAITLISTED',
  'PENDING_PAYMENT',
  'CONFIRMED',
  'CHECKED_IN',
  'REFUND_PENDING',
]

export function MyTicketsPage() {
  const [params, setParams] = useSearchParams()
  const tab = params.get('tab') === 'history' ? 'history' : 'active'
  const page = Number(params.get('page') || '0')

  const { data, isLoading } = useQuery({
    queryKey: ['my-registrations', tab, page],
    queryFn: () => registrationsApi.myList({ page, size: 20 }),
  })

  const items = (data?.items ?? []).filter((r) =>
    tab === 'active' ? activeStatuses.includes(r.status) : !activeStatuses.includes(r.status),
  )

  return (
    <div>
      <PageHeader title="Vé của tôi" />
      <Tabs
        activeKey={tab}
        onChange={(k) => setParams({ tab: k === 'history' ? 'history' : 'active', page: '0' })}
        items={[
          { key: 'active', label: 'Đang hiệu lực' },
          { key: 'history', label: 'Lịch sử' },
        ]}
      />
      <Table<RegistrationListItem>
        rowKey="code"
        loading={isLoading}
        dataSource={items}
        pagination={{
          current: page + 1,
          pageSize: 20,
          total: data?.totalElements,
          onChange: (p) => setParams({ tab, page: String(p - 1) }),
        }}
        columns={[
          { title: 'Mã vé', dataIndex: 'code' },
          { title: 'Sự kiện', dataIndex: 'eventTitle' },
          { title: 'Bắt đầu', dataIndex: 'eventStartAt', render: (v) => formatDateTime(v) },
          { title: 'Trạng thái', dataIndex: 'status', render: (s) => <RegistrationStatusTag status={s} /> },
          { title: 'Số tiền', dataIndex: 'amountDue', render: (v) => <MoneyText value={v} /> },
          {
            title: '',
            render: (_, row) => (
              <Link to={`/ve-cua-toi/${row.code}`}>
                <Button type="link">Chi tiết</Button>
              </Link>
            ),
          },
        ]}
      />
    </div>
  )
}
