private fun performPullToRefresh() {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.50f
        val startY = metrics.heightPixels * 0.14f
        val dropY = metrics.heightPixels * 0.34f

        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, dropY)
        }

        // Catch -> drag -> brief hold -> release
        val dragStroke = GestureDescription.StrokeDescription(path, 0L, 450L, true)
        val holdPath = Path().apply {
            moveTo(x, dropY)
            lineTo(x, dropY)
        }
        val holdStroke = GestureDescription.StrokeDescription(holdPath, 450L, 120L, false)

        val gesture = GestureDescription.Builder()
            .addStroke(dragStroke)
            .addStroke(holdStroke)
            .build()

        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                RefreshState.reloadCount++
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                // Agar custom container swipe cancel kare to fallback na chalayen taake tab shift na ho
            }
        }, null)
    }
