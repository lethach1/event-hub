import type { EventListItem } from '../types/event'
import { fileUrl } from '../utils/fileUrl'

const BLOCK_COLORS = ['#0f4c5c', '#9a3412', '#4d5b2a', '#6b3f4b', '#57534e']

/** Ảnh bìa; chưa có ảnh thì dùng khối màu theo danh mục (DESIGN.md mục 4). */
export function EventCover({
  event,
}: {
  event: Pick<EventListItem, 'title' | 'coverImage' | 'categoryId' | 'categoryName'>
}) {
  if (event.coverImage) return <img src={fileUrl(event.coverImage)} alt={`Ảnh bìa ${event.title}`} />
  return (
    <div className="cover-block" style={{ background: BLOCK_COLORS[(event.categoryId ?? 0) % BLOCK_COLORS.length] }}>
      {event.categoryName ?? 'Sự kiện'}
    </div>
  )
}
