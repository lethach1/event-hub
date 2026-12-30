import { Pagination, Rate } from 'antd'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { eventsApi } from '../api/events'
import { formatDate } from '../utils/datetime'
import { EmptyState } from './EmptyState'
import { PageState } from './PageState'

const PAGE_SIZE = 10

export function ReviewList({ eventId }: { eventId: number }) {
  const [page, setPage] = useState(0)
  const query = useQuery({
    queryKey: ['event-reviews', eventId, page],
    queryFn: () => eventsApi.reviews(eventId, { page, size: PAGE_SIZE }),
    placeholderData: keepPreviousData,
  })

  return (
    <PageState query={query}>
      {(reviews) =>
        reviews.items.length === 0 ? (
          <EmptyState description="Chưa có đánh giá nào" />
        ) : (
          <>
            {reviews.items.map((r, i) => (
              <article className="review" key={`${r.createdAt}-${i}`}>
                <strong>{r.reviewerName}</strong> <Rate disabled value={r.rating} style={{ fontSize: 14 }} />{' '}
                <span className="muted">{formatDate(r.createdAt)}</span>
                {r.comment ? <div className="description">{r.comment}</div> : null}
              </article>
            ))}
            <Pagination
              size="small"
              hideOnSinglePage
              showSizeChanger={false}
              current={page + 1}
              pageSize={PAGE_SIZE}
              total={reviews.totalElements}
              onChange={(p) => setPage(p - 1)}
            />
          </>
        )
      }
    </PageState>
  )
}
