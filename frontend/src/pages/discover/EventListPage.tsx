import { Button, Col, Form, Input, Pagination, Row, Select, Space, Switch } from 'antd'
import { useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import { categoriesApi } from '../../api/categories'
import { eventsApi } from '../../api/events'
import { EventCard } from '../../components/EventCard'
import { EmptyState } from '../../components/EmptyState'
import { PageHeader } from '../../components/PageHeader'
import type { EventFormat } from '../../types/enums'

export function EventListPage() {
  const [params, setParams] = useSearchParams()
  const q = params.get('q') || undefined
  const categoryId = params.get('categoryId') ? Number(params.get('categoryId')) : undefined
  const format = (params.get('format') as EventFormat | null) || undefined
  const freeOnly = params.get('freeOnly') === '1'
  const paidOnly = params.get('paidOnly') === '1'
  const hasSeats = params.get('hasSeats') === '1'
  const page = Number(params.get('page') || '0')

  const { data: categories } = useQuery({ queryKey: ['categories'], queryFn: categoriesApi.list })
  const { data, isLoading } = useQuery({
    queryKey: ['events', { q, categoryId, format, freeOnly, paidOnly, hasSeats, page }],
    queryFn: () =>
      eventsApi.list({
        q,
        categoryId,
        format,
        freeOnly: freeOnly || undefined,
        paidOnly: paidOnly || undefined,
        hasSeats: hasSeats || undefined,
        page,
        size: 12,
      }),
  })

  const setFilter = (patch: Record<string, string | undefined>) => {
    const next = new URLSearchParams(params)
    Object.entries(patch).forEach(([k, v]) => {
      if (!v) next.delete(k)
      else next.set(k, v)
    })
    if (!('page' in patch)) next.set('page', '0')
    setParams(next)
  }

  const clearFilters = () => setParams({})

  return (
    <div>
      <PageHeader title="Danh sách sự kiện" />
      <Form layout="inline" style={{ marginBottom: 16, rowGap: 8 }}>
        <Form.Item>
          <Input.Search
            defaultValue={q}
            placeholder="Tìm kiếm"
            allowClear
            onSearch={(value) => setFilter({ q: value || undefined })}
            style={{ width: 220 }}
          />
        </Form.Item>
        <Form.Item>
          <Select
            allowClear
            placeholder="Danh mục"
            style={{ width: 180 }}
            value={categoryId}
            options={(categories ?? []).map((c) => ({ value: c.id, label: c.name }))}
            onChange={(v) => setFilter({ categoryId: v != null ? String(v) : undefined })}
          />
        </Form.Item>
        <Form.Item>
          <Select
            allowClear
            placeholder="Hình thức"
            style={{ width: 140 }}
            value={format}
            options={[
              { value: 'OFFLINE', label: 'Offline' },
              { value: 'ONLINE', label: 'Online' },
            ]}
            onChange={(v) => setFilter({ format: v })}
          />
        </Form.Item>
        <Form.Item label="Miễn phí">
          <Switch checked={freeOnly} onChange={(v) => setFilter({ freeOnly: v ? '1' : undefined, paidOnly: undefined })} />
        </Form.Item>
        <Form.Item label="Có phí">
          <Switch checked={paidOnly} onChange={(v) => setFilter({ paidOnly: v ? '1' : undefined, freeOnly: undefined })} />
        </Form.Item>
        <Form.Item label="Còn chỗ">
          <Switch checked={hasSeats} onChange={(v) => setFilter({ hasSeats: v ? '1' : undefined })} />
        </Form.Item>
        <Form.Item>
          <Button onClick={clearFilters}>Xóa bộ lọc</Button>
        </Form.Item>
      </Form>

      {isLoading ? (
        <Space>Đang tải...</Space>
      ) : !data?.items.length ? (
        <EmptyState description="Không tìm thấy dữ liệu phù hợp (MSG-06)" actionLabel="Xóa bộ lọc" onAction={clearFilters} />
      ) : (
        <>
          <Row gutter={[16, 16]}>
            {data.items.map((event) => (
              <Col xs={24} sm={12} md={8} lg={6} key={event.id}>
                <EventCard event={event} />
              </Col>
            ))}
          </Row>
          <div style={{ marginTop: 24, textAlign: 'center' }}>
            <Pagination
              current={page + 1}
              pageSize={12}
              total={data.totalElements}
              onChange={(p) => setFilter({ page: String(p - 1) })}
            />
          </div>
        </>
      )}
    </div>
  )
}
