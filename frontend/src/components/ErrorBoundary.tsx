import { Button, Result } from 'antd'
import { Component, type ReactNode } from 'react'

/** Một trang lỗi (kể cả không tải được mã trang sau khi có bản mới) thì vẫn còn menu và nút tải lại. */
export class ErrorBoundary extends Component<{ children: ReactNode }, { failed: boolean }> {
  state = { failed: false }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  render() {
    if (!this.state.failed) return this.props.children
    return (
      <Result
        status="error"
        title="Trang gặp lỗi"
        subTitle="Tải lại trang để thử lại."
        extra={
          <Button type="primary" onClick={() => window.location.reload()}>
            Tải lại
          </Button>
        }
      />
    )
  }
}
