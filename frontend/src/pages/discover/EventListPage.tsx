import { Button, Pagination, Select } from 'antd'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { categoriesApi } from '../../api/categories'
import { eventsApi } from '../../api/events'
import { DateRangeFilter } from '../../components/DateRangeFilter'
import { EmptyState } from '../../components/EmptyState'
import { EventCard } from '../../components/EventCard'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { SearchBox } from '../../components/SearchBox'
import { dayRange } from '../../utils/datetime'
import { formatLabels, toOptions } from '../../utils/labels'
import { usePageInRange, useSearchFilters } from '../../utils/searchFilters'

const PAGE_SIZE = 12

export function EventListPage() {
  const filters = useSearchFilters()
  const q = filters.text('q')
  const categoryId = filters.id('categoryId')
  const format = filters.choice('format', ['OFFLINE', 'ONLINE'])
  const price = filters.choice('price', ['free', 'paid'])
  const seats = filters.choice('hasSeats', ['1', '0'])
  const from = filters.text('from')
  const to = filters.text('to')

  const { data: categories } = useQuery({ queryKey: ['categories'], queryFn: categoriesApi.list })
  const search = {
    q,
    categoryId,
    format,
    freeOnly: price === 'free' || undefined,
    paidOnly: price === 'paid' || undefined,
    hasSeats: seats ? seats === '1' : undefined,
    ...dayRange(from, to),
    page: filters.page,
    size: PAGE_SIZE,
  }
  const query = useQuery({
    queryKey: ['events', search],
    queryFn: () => eventsApi.list(search),
    placeholderData: keepPreviousData,
  })
  usePageInRange(filters, query.data)

  return (
    <>
      <PageHeader title="Sự kiện" />
      <div className="filters">
        <label>
          Từ khóa
          <SearchBox value={q} placeholder="Tên sự kiện" onSearch={(value) => filters.setFilter({ q: value })} />
        </label>
        <label>
          Danh mục
          <Select
            allowClear
            placeholder="Tất cả"
            style={{ width: 170 }}
            value={categoryId}
            options={(categories ?? []).map((c) => ({ value: c.id, label: c.name }))}
            onChange={(v) => filters.setFilter({ categoryId: v })}
          />
        </label>
        <label>
          Thời gian
          <DateRangeFilter from={from} to={to} onChange={filters.setFilter} />
        </label>
        <label>
          Hình thức
          <Select
            allowClear
            placeholder="Tất cả"
            style={{ width: 120 }}
            value={format}
            options={toOptions(formatLabels)}
            onChange={(v) => filters.setFilter({ format: v })}
          />
        </label>
        <label>
          Giá vé
          <Select
            allowClear
            placeholder="Tất cả"
            style={{ width: 120 }}
            value={price}
            options={[
              { value: 'free', label: 'Miễn phí' },
              { value: 'paid', label: 'Có phí' },
            ]}
            onChange={(v) => filters.setFilter({ price: v })}
          />
        </label>
        <label>
          Chỗ
          <Select
            allowClear
            placeholder="Tất cả"
            style={{ width: 120 }}
            value={seats}
            options={[
              { value: '1', label: 'Còn chỗ' },
              { value: '0', label: 'Đã đủ' },
            ]}
            onChange={(v) => filters.setFilter({ hasSeats: v })}
          />
        </label>
        <Button onClick={filters.clear}>Xóa bộ lọc</Button>
      </div>

      <PageState query={query}>
        {(page) =>
          page.items.length === 0 ? (
            <EmptyState
              description="Không tìm thấy sự kiện nào phù hợp"
              actionLabel="Xóa bộ lọc"
              onAction={filters.clear}
            />
          ) : (
            <>
              <div className="event-grid" aria-busy={query.isPlaceholderData}>
                {page.items.map((event) => (
                  <EventCard key={event.id} event={event} />
                ))}
              </div>
              <Pagination
                align="center"
                style={{ marginTop: 32 }}
                {...filters.pagination(page.totalElements, PAGE_SIZE)}
              />
            </>
          )
        }
      </PageState>
    </>
  )
}
