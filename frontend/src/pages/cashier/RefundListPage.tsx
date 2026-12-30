import { Button, Table } from 'antd'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { cashierApi } from '../../api/cashier'
import { EmptyState } from '../../components/EmptyState'
import { MoneyText } from '../../components/MoneyText'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { SearchBox } from '../../components/SearchBox'
import type { CashierRegistration } from '../../types/cashier'
import { usePageInRange, useSearchFilters } from '../../utils/searchFilters'

const PAGE_SIZE = 20

export function RefundListPage() {
  const filters = useSearchFilters()
  const q = filters.text('q')
  const search = { q, page: filters.page, size: PAGE_SIZE }
  const query = useQuery({
    queryKey: ['cashier-refunds', search],
    queryFn: () => cashierApi.refunds(search),
    placeholderData: keepPreviousData,
  })
  usePageInRange(filters, query.data)

  return (
    <>
      <PageHeader title="Chờ hoàn tiền" />
      <div className="filters">
        <label>
          Tìm kiếm
          <SearchBox
            value={q}
            placeholder="Mã đăng ký, tên, email, số điện thoại"
            onSearch={(value) => filters.setFilter({ q: value })}
          />
        </label>
      </div>
      <PageState query={query}>
        {(page) => (
          <Table<CashierRegistration>
            className="table-striped"
            size="middle"
            rowKey="code"
            loading={query.isPlaceholderData}
            dataSource={page.items}
            scroll={{ x: 1000 }}
            locale={{ emptyText: <EmptyState description="Không có yêu cầu hoàn tiền nào đang chờ" /> }}
            pagination={filters.pagination(page.totalElements, PAGE_SIZE)}
            columns={[
              { title: 'Mã đăng ký', dataIndex: 'code', render: (v: string) => <span className="mono">{v}</span> },
              {
                title: 'Người đăng ký',
                dataIndex: 'attendeeName',
                render: (name: string, row) => (
                  <>
                    {name}
                    <div className="muted">{row.attendeePhone}</div>
                  </>
                ),
              },
              { title: 'Sự kiện', dataIndex: 'eventTitle' },
              {
                title: 'Đã thu',
                dataIndex: 'amountReceived',
                align: 'right',
                render: (v: number, row) => (
                  <>
                    <MoneyText value={v} />
                    <div className="mono muted">{row.receiptCode}</div>
                  </>
                ),
              },
              {
                title: 'Người hủy',
                render: (_, row) => (row.cancelledByOrganizer ? 'Ban tổ chức' : 'Người tham gia'),
              },
              { title: 'Lý do hủy', dataIndex: 'cancelReason', render: (v?: string | null) => v || '—' },
              {
                title: '',
                render: (_, row) => (
                  <Link to={`/cashier/refunds/${row.code}`}>
                    <Button size="small">Xử lý</Button>
                  </Link>
                ),
              },
            ]}
          />
        )}
      </PageState>
    </>
  )
}
