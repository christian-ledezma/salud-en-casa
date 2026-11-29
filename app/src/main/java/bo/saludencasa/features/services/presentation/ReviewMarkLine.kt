package bo.saludencasa.features.services.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import bo.saludencasa.R
import bo.saludencasa.features.services.domain.model.ReviewMark
import bo.saludencasa.ui.components.StarsRead
import bo.saludencasa.ui.theme.ExtraShapes
import bo.saludencasa.ui.theme.Spacing

// What a card of «Mis atenciones» says about the rating (docs/decisions.md, 2026-11-28, HU-31).
@Composable
internal fun ReviewMarkLine(
    mark: ReviewMark,
    modifier: Modifier = Modifier,
) {
    when (mark) {
        is ReviewMark.Rated -> {
            FlowRow(
                modifier = modifier,
                horizontalArrangement = Arrangement.spacedBy(Spacing.scale8),
                verticalArrangement = Arrangement.spacedBy(Spacing.scale4),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.review_mine_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StarsRead(rating = mark.rating)
            }
        }

        ReviewMark.ToRate -> {
            Text(
                text = stringResource(R.string.review_to_rate_mark),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier =
                    modifier
                        .clip(ExtraShapes.pill)
                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                        .padding(horizontal = Spacing.scale8, vertical = Spacing.scale4),
            )
        }

        ReviewMark.None -> {}
    }
}
